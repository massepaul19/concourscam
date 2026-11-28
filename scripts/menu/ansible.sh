ansible_lancer() { # fichier
  local pb="$1" ip user cle args essai=()
  export ANSIBLE_CONFIG="$PWD/ansible/ansible.cfg"
  [ -s "$pb" ] || { clear; echo "$pb est encore vide."; pause; return; }
  choisir "Cible de ${pb##*/}" "Cette machine" "Serveur distant (SSH)" "Retour" || return
  case $CHOIX in
    0) args=(-i "localhost," -c local) ;;
    1) clear
       read -rp "Adresse IP ou nom : " ip
       read -rp "Utilisateur : " user
       read -rp "Clé privée [$HOME/.ssh/id_ed25519] : " cle
       [ -n "$ip" ] && [ -n "$user" ] || return
       args=(-i "$ip," -u "$user" --private-key "${cle:-$HOME/.ssh/id_ed25519}") ;;
    *) return ;;
  esac
  choisir "Mode" "Simulation (--check)" "Exécution réelle" "Retour" || return
  case $CHOIX in
    0) essai=(--check) ;;
    1) clear; confirmer "Ce playbook va modifier la machine. Continuer ?" || return ;;
    *) return ;;
  esac
  lancer ansible-playbook "${args[@]}" -K "${essai[@]+"${essai[@]}"}" "$pb"
}

menu_ansible() {
  local f fichiers noms
  while :; do
    fichiers=(); noms=()
    for f in ansible/playbooks/*.yml; do
      fichiers+=("$f")
      if [ -s "$f" ]; then noms+=("${f##*/}"); else noms+=("${f##*/} (vide)"); fi
    done
    choisir "Ansible" "${noms[@]}" "Retour" || return
    [ "$CHOIX" -lt "${#fichiers[@]}" ] || return
    ansible_lancer "${fichiers[$CHOIX]}"
  done
}
