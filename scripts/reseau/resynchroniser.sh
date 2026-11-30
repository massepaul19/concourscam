#!/usr/bin/env bash
# Resynchroniser un agent k3s après un changement d'adresse du serveur (autre Wi-Fi, autre réseau).
# Usage : bash resynchroniser.sh [--simulation] [ADRESSE_AGENT] [UTILISATEUR] [PASSERELLE]
# Défauts : 192.168.100.10  student  192.168.100.1
set -u

SIMU=0
[ "${1:-}" = "--simulation" ] && { SIMU=1; shift; }
AGENT="${1:-192.168.100.10}"
UTIL="${2:-student}"
PASSERELLE="${3:-192.168.100.1}"
KUBECONFIG_K3S="${K3S_KUBECONFIG:-$HOME/.kube/k3s-concourscam.yaml}"
FICHIER_AGENT=/etc/systemd/system/k3s-agent.service.env

# 1. Adresse actuelle du PC : celle de la route vers Internet
srv="$(ip -4 route get 1.1.1.1 2>/dev/null | sed -n 's/.* src \([0-9.]*\).*/\1/p' | head -1)"
[ -n "$srv" ] || { echo "✘ aucune route réseau : connecte-toi à un point d'accès"; exit 1; }
case "$srv" in
  10.0.2.*|192.168.100.*)
    echo "✘ l'adresse $srv est dans une plage réservée au labo (NAT 10.0.2.x ou lien 192.168.100.x)."
    echo "  L'agent la confondrait avec son propre réseau : changer de point d'accès."
    exit 1 ;;
esac
echo "✔ adresse actuelle du PC : $srv"

# 2. Le serveur k3s écoute-t-il, et son certificat accepte-t-il cette adresse ?
if timeout 3 bash -c "</dev/tcp/$srv/6443" 2>/dev/null; then
  echo "✔ le port 6443 répond sur cette adresse"
else
  echo "✘ le port 6443 ne répond pas sur $srv : k3s est-il démarré ?"; exit 1
fi
motif="IP Address:${srv//./\\.}(,|$)"
if echo | openssl s_client -connect 127.0.0.1:6443 2>/dev/null \
     | openssl x509 -noout -ext subjectAltName 2>/dev/null | grep -qE "$motif"; then
  echo "✔ le certificat du serveur accepte cette adresse"
else
  echo "⚠ le certificat du serveur ne contient pas $srv : l'agent refusera la connexion."
  echo "  Redémarrer k3s sur le PC (sudo systemctl restart k3s) l'ajoute normalement."
  read -rp "Continuer quand même ? (o/N) " r; [ "$r" = o ] || exit 1
fi

# 3. L'agent est-il joignable par le lien de labo ?
if ping -c 1 -W 2 "$AGENT" >/dev/null 2>&1; then
  echo "✔ l'agent $AGENT répond"
else
  echo "✘ l'agent $AGENT ne répond pas (Proxmox lancé ? tap-lab créée ?)"; exit 1
fi

# 4. Ce qui sera fait dans l'agent
cmd="test -f $FICHIER_AGENT && ip route replace ${srv}/32 via ${PASSERELLE} \
&& sed -i \"s#^K3S_URL=.*#K3S_URL='https://${srv}:6443'#\" $FICHIER_AGENT \
&& systemctl restart k3s-agent && echo RESYNC_OK"
echo
echo "Sur $UTIL@$AGENT (avec sudo) :"
echo "  1. route vers le serveur :  ip route replace ${srv}/32 via ${PASSERELLE}"
echo "  2. adresse du serveur dans $FICHIER_AGENT :  K3S_URL='https://${srv}:6443'"
echo "  3. redémarrage de l'agent k3s"
echo "La route est temporaire : elle disparaît au redémarrage de la machine, relancer ce script."
if [ "$SIMU" = 1 ]; then echo; echo "(simulation : rien n'a été modifié)"; exit 0; fi
read -rp "Appliquer ? (o/N) " r; [ "$r" = o ] || exit 0

# 5. Application (le mot de passe de $UTIL est demandé, puis celui de sudo)
ssh -t -o PubkeyAuthentication=no -o PreferredAuthentications=password,keyboard-interactive \
    -o StrictHostKeyChecking=accept-new "$UTIL@$AGENT" "sudo sh -c $(printf '%q' "$cmd")"
code=$?
[ "$code" = 0 ] || { echo "✘ la commande distante a échoué (code $code)"; exit "$code"; }

# 6. Résultat
echo; echo "Attente de 20 s puis état du cluster :"; sleep 20
kubectl --kubeconfig "$KUBECONFIG_K3S" --request-timeout=8s get nodes -o wide 2>&1 | tail -4
echo "Si l'agent reste « NotReady », lire son journal : sudo journalctl -u k3s-agent -n 25 (dans la machine)."
