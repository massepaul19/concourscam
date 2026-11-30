# Déplacement d'un conteneur d'une machine à une autre : classement, scan, étapes cochées.
# Chargé à la fin de scripts/menu/reseau.sh (remplace menu_reseau et reseau_placer).

ETAPES=(); ETATS=()

# Affiche toutes les étapes avec leur état.
reseau_liste() {
  local i marque
  echo "ÉTAPES"
  for i in "${!ETAPES[@]}"; do
    case "${ETATS[$i]:-}" in
      ok) marque="[✔]" ;; cours) marque="[▶]" ;; sans) marque="[–]" ;; echec) marque="[✘]" ;; *) marque="[ ]" ;;
    esac
    printf '  %s %d. %s%s\n' "$marque" "$((i+1))" "${ETAPES[$i]}" "$([ "${ETATS[$i]:-}" = sans ] && echo ' (sans objet)')"
  done
  echo
}

reseau_etape() { ETATS[$1]=cours; clear; reseau_liste; }
reseau_fin() { clear; reseau_liste; }

# Liste "genre nom catégorie" de tous les conteneurs du projet.
reseau_catalogue() {
  kc -n concourscam get statefulset,deployment -o json | python3 -c '
import json, sys
lignes = []
for o in json.load(sys.stdin)["items"]:
    nom, s = o["metadata"]["name"], o["spec"]
    if s.get("volumeClaimTemplates"):
        rang, cat = 3, "donnees"
    elif nom in ("gateway", "keycloak"):
        rang, cat = 2, "acces"
    else:
        rang, cat = 1, "application"
    lignes.append((rang, nom, o["kind"].lower(), cat, s.get("replicas", 1)))
for _, nom, genre, cat, rep in sorted(lignes):
    print(genre, nom, cat, rep)
'
}

# "machine prêt redémarrages arrêt nom" pour chaque pod d'un déploiement.
reseau_pods() {
  local sel
  sel="$(kc -n concourscam get deploy "$1" -o json | python3 -c 'import json,sys
print(",".join(f"{k}={v}" for k,v in json.load(sys.stdin)["spec"]["selector"]["matchLabels"].items()))')"
  kc -n concourscam get pods -l "$sel" -o json | python3 -c '
import json, sys
for p in json.load(sys.stdin)["items"]:
    e = p["status"].get("containerStatuses", [])
    pret = int(bool(e) and all(c.get("ready") for c in e))
    print(p["spec"].get("nodeName", "-"), pret, sum(c.get("restartCount", 0) for c in e),
          int("deletionTimestamp" in p["metadata"]), p["metadata"]["name"])
'
}

# Placement, démarrage suivi en direct, arrêt de l'ancien. $3 : rang de la 1re de ces 3 étapes.
reseau_suivre() { # service machine rang
  local svc="$1" cible="$2" r="$3" debut n pret red arret nom nouveau etat restes touche err
  reseau_etape "$r"
  kc -n concourscam patch deploy "$svc" -p "{\"spec\":{\"template\":{\"spec\":{\"nodeSelector\":{\"kubernetes.io/hostname\":\"$cible\"}}}}}" >/dev/null \
    || { ETATS[$r]=echec; return 1; }
  ETATS[$r]=ok

  reseau_etape "$((r+1))"
  echo "Touche q : arrêter de suivre (le démarrage continue)."
  debut=$SECONDS
  while :; do
    nouveau=0; etat="en attente du pod"
    while read -r n pret red arret nom; do
      [ "$n" = "$cible" ] && [ "$arret" = 0 ] || continue
      etat="pod créé, pas encore prêt (redémarrages : $red)"
      [ "$pret" = 1 ] && nouveau=1
      if [ "$pret" = 0 ] && [ "$red" -gt 0 ]; then
        err="$(kc -n concourscam logs "$nom" --previous 2>/dev/null | grep -E 'Caused by|ERROR' | tail -1 | cut -c1-90)"
        [ -n "$err" ] && etat="$etat | $err"
      fi
    done < <(reseau_pods "$svc")
    [ "$nouveau" = 1 ] && break
    printf '\r\033[K… %3ds  %s' "$((SECONDS-debut))" "$etat"
    touche=""; read -rs -t 5 -n 1 touche
    if [ "$touche" = q ] || [ $((SECONDS-debut)) -ge 600 ]; then
      echo; echo "⚠ nouveau pod pas encore prêt : l'ancien reste actif"; return 1
    fi
  done
  ETATS[$((r+1))]=ok

  reseau_etape "$((r+2))"
  debut=$SECONDS
  while [ "$(reseau_pods "$svc" | awk -v c="$cible" '$1!=c || $4==1' | wc -l)" -gt 0 ]; do
    if [ $((SECONDS-debut)) -ge 90 ]; then echo; echo "⚠ l'ancien pod est encore là (normal si sa machine est coupée)"; return 1; fi
    printf '\r\033[K… %3ds' "$((SECONDS-debut))"; sleep 3
  done
  ETATS[$((r+2))]=ok
  reseau_fin
}

# Utilisé aussi par la surveillance des machines.
reseau_placer() { # service machine
  ETAPES=("Placement de $1 sur $2" "Démarrage sur $2" "Arrêt de l'ancien pod"); ETATS=()
  reseau_suivre "$1" "$2" 0
}

# Depuis la destination, essaie de joindre les autres machines (ping seulement).
reseau_liaisons() { # destination utilisateur adresse
  local cibles
  cibles="$(kc get nodes -o jsonpath='{range .items[*]}{.metadata.name}{" "}{.status.addresses[?(@.type=="InternalIP")].address}{"\n"}{end}' \
    | awk -v d="$1" '$1!=d && $2 ~ /^[0-9.]+$/ && $1 ~ /^[a-z0-9.-]+$/ {printf "%s:%s ", $1, $2}')"
  echo "  Liaisons depuis $1 (ping ; ne teste pas le tunnel des pods) et mémoire :"
  reseau_ssh "$2@$3" "for c in $cibles; do if ping -c1 -W2 \${c#*:} >/dev/null 2>&1; then echo \"    ✔ \${c%%:*} (\${c#*:})\"; else echo \"    ✘ \${c%%:*} (\${c#*:}) injoignable\"; fi; done; awk '/MemAvailable/{print \"    mémoire disponible : \" int(\$2/1024) \" Mo\"}' /proc/meminfo"
}

# Affiche ce qui va se passer avant de toucher à quoi que ce soit.
reseau_scan() { # service machine utilisateur adresse distante(0/1)
  local svc="$1" images img taille libre
  echo "SCAN DE $svc → $2"
  echo
  echo "  Emplacement actuel :"
  reseau_pods "$svc" | awk '{printf "    - %s (%s)\n", $1, ($2==1 ? "prêt" : "pas prêt")}'
  echo "  Image(s) :"
  images="$(kc -n concourscam get deploy "$svc" -o jsonpath='{.spec.template.spec.containers[*].image}')"
  for img in $images; do
    taille="$(docker image inspect "$img" --format '{{.Size}}' 2>/dev/null)"
    if [ -n "$taille" ]; then echo "    - $img ($((taille/1048576)) Mo à envoyer)"
    else echo "    - $img (absente de Docker : la machine la téléchargera)"; fi
  done
  echo "  Adresses déclarées sur ce conteneur (elles ne se déplacent pas) :"
  kc -n concourscam get deploy "$svc" -o json | python3 -c '
import json, re, sys
for c in json.load(sys.stdin)["spec"]["template"]["spec"]["containers"]:
    for e in c.get("env", []):
        n, v = e["name"], e.get("value", "")
        if v and re.search("URL|URI|HOST|SERVERS|ENDPOINT|ISSUER", n):
            print("    -", n, "=", v)
'
  echo "  Mémoire :"
  echo "    - limite du conteneur : $(kc -n concourscam get deploy "$svc" -o jsonpath='{.spec.template.spec.containers[0].resources.limits.memory}')"
  if [ "$5" = 1 ]; then reseau_liaisons "$2" "$3" "$4" || return 1; fi
}

reseau_compte() { # machine : dernier utilisateur enregistré
  python3 -c 'import json,os,sys
try: print(json.load(open(os.path.expanduser("~/.config/concourscam/machines.json"))).get(sys.argv[1],""))
except (OSError, ValueError): pass' "$1"
}

reseau_deplacer() {
  local noms cats libelles dests dlib svc cat genre nom rep ou n d ip user defaut local_node distante images img taille envoi r
  local_node="$(reseau_noeud_local)"
  while :; do
    noms=(); cats=(); libelles=()
    while read -r genre nom cat rep; do
      if [ "$genre" = deployment ]; then ou="$(reseau_pods "$nom" | awk '$4==0{print $1}' | sort -u | paste -sd+ -)"; else ou=""; fi
      noms+=("$nom"); cats+=("$cat")
      case "$cat" in
        application) libelles+=("$(printf '%-22s %-12s Application' "$nom" "${ou:--}")") ;;
        acces)       libelles+=("$(printf '%-22s %-12s Accès et identité' "$nom" "${ou:--}")") ;;
        *)           libelles+=("$(printf '%-22s %-12s Données (bloqué)' "$nom" "-")") ;;
      esac
    done < <(reseau_catalogue)
    choisir "1. Quel conteneur déplacer ? (nom, machine actuelle, catégorie)" "${libelles[@]}" "Retour" || return
    [ "$CHOIX" -lt "${#noms[@]}" ] || return
    svc="${noms[$CHOIX]}"; cat="${cats[$CHOIX]}"
    clear
    if [ "$cat" = donnees ]; then
      echo "✘ $svc possède un disque de données, qui ne suit pas le conteneur."
      echo "  Le déplacer demande une sauvegarde puis une restauration : non disponible ici."
      pause; continue
    fi
    ou="$(reseau_pods "$svc" | awk '$4==0{print $1}' | sort -u | paste -sd+ -)"

    dests=(); dlib=()
    while read -r n; do
      [ -n "$n" ] && [ "$n" != "$ou" ] || continue
      dests+=("$n")
      if [ "$n" = "$local_node" ]; then dlib+=("$n (ce PC)"); else dlib+=("$n"); fi
    done < <(kc get nodes -o jsonpath='{range .items[*]}{.metadata.name}{"\n"}{end}')
    [ ${#dests[@]} -gt 0 ] || { clear; echo "Aucune autre machine disponible."; pause; continue; }
    choisir "2. $svc est sur ${ou:-?}. Vers quelle machine ?" "${dlib[@]}" "Retour" || continue
    [ "$CHOIX" -lt "${#dests[@]}" ] || continue
    d="${dests[$CHOIX]}"
    ip="$(kc get node "$d" -o jsonpath='{.status.addresses[?(@.type=="InternalIP")].address}')"
    clear
    distante=0; user=""
    if [ "$d" != "$local_node" ]; then
      distante=1
      defaut="$(reseau_compte "$d")"
      read -rp "Utilisateur SSH sur $d ($ip)${defaut:+ [$defaut]} : " user
      user="${user:-$defaut}"
      [ -n "$user" ] || continue
    fi

    images="$(kc -n concourscam get deploy "$svc" -o jsonpath='{.spec.template.spec.containers[*].image}')"
    envoi=0
    for img in $images; do
      [ "$distante" = 1 ] || continue
      if docker image inspect "$img" >/dev/null 2>&1; then envoi=1
      elif [ "${img#concourscam/}" != "$img" ]; then
        echo "✘ $img n'est pas dans le Docker de ce PC et ne peut pas être téléchargée."; pause; continue 2
      fi
    done

    echo
    reseau_scan "$svc" "$d" "$user" "$ip" "$distante" || { echo "✘ scan impossible"; pause; continue; }
    ETAPES=("Envoi de l'image de ce PC vers $d" "Import de l'image dans $d" "Placement de $svc sur $d" \
            "Démarrage sur $d" "Arrêt de l'ancien pod sur ${ou:-?}")
    ETATS=()
    [ "$envoi" = 1 ] || { ETATS[0]=sans; ETATS[1]=sans; }
    echo; reseau_liste
    confirmer "Lancer ?" || continue
    [ "$distante" = 0 ] || python3 "$MACHINES_PY" noter "$d" "$user" >/dev/null

    if [ "$envoi" = 1 ]; then
      reseau_etape 0
      for img in $images; do
        taille="$(docker image inspect "$img" --format '{{.Size}}' 2>/dev/null)"
        [ -n "$taille" ] || continue
        docker save "$img" | { if command -v pv >/dev/null; then pv -pterb -s "$taille"; else cat; fi; } | gzip \
          | reseau_ssh "$user@$ip" 'cat > /tmp/cc-image.tgz' \
          || { ETATS[0]=echec; reseau_fin; echo "✘ $svc non déplacé"; pause; continue 2; }
        ETATS[0]=ok
        reseau_etape 1
        echo "1 à 3 min sans affichage ; mot de passe sudo de $user si demandé."
        reseau_ssh -t "$user@$ip" 'gunzip -c /tmp/cc-image.tgz | sudo k3s ctr -n k8s.io images import - >/dev/null; r=$?; rm -f /tmp/cc-image.tgz; exit $r' \
          || { ETATS[1]=echec; reseau_fin; echo "✘ $svc non déplacé"; pause; continue 2; }
        ETATS[1]=ok
      done
    fi

    if reseau_suivre "$svc" "$d" 2; then
      echo "✔ DÉPLACEMENT TERMINÉ : $svc est passé de ${ou:-?} à $d"
    else
      echo "⚠ DÉPLACEMENT NON CONFIRMÉ : vérifie dans « Machines et services placés »"
    fi
    pause
  done
}

# Remet à jour une machine agent après un changement d'adresse du PC (autre Wi-Fi).
reseau_resynchroniser() {
  local ip user
  read -rp "Adresse de la machine [192.168.100.10] : " ip
  read -rp "Utilisateur [student] : " user
  bash scripts/reseau/resynchroniser.sh "${ip:-192.168.100.10}" "${user:-student}"
}

menu_reseau() {
  while :; do
    choisir "Machines en réseau" "Vérifier le réseau" "Inviter une machine" "Machines et services placés" \
      "Déplacer un conteneur" "Surveiller les machines" "Resynchroniser une machine" "Retour" || return
    case $CHOIX in
      0) lancer reseau_verifier ;;
      1) lancer reseau_inviter ;;
      2) lancer reseau_etat ;;
      3) reseau_deplacer ;;
      4) reseau_surveiller ;;
      5) lancer reseau_resynchroniser ;;
      *) return ;;
    esac
  done
}
