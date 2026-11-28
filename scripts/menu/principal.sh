# Menu d'entrée : un domaine par ligne. Chargé par scripts/dev.sh.
menu() {
  local o=("Développement   conteneurs, logs, bases" "Tests           scripts de scripts/test"
           "Kubernetes      cluster kind, images, déploiement" "Ansible         installation locale ou par SSH"
           "CI/CD           workflows GitHub" "Vitrine         tunnel vers le VPS" "Quitter")
  while :; do
    choisir "ConcoursCam" "${o[@]}" || break
    case $CHOIX in
      0) menu_dev ;;
      1) menu_tests ;;
      2) menu_k8s ;;
      3) menu_ansible ;;
      4) menu_ci ;;
      5) menu_vitrine ;;
      *) break ;;
    esac
  done
  clear
}

# Lance une commande, affiche son résultat, attend Entrée. Ctrl+C revient au menu.
lancer() {
  clear
  printf '$ %s\n\n' "$*"
  trap ':' INT
  "$@" || printf '\n  ✘ la commande a échoué\n'
  trap - INT
  pause
}

confirmer() { local r; read -rp "$1 (o/N) " r; [ "$r" = o ]; }
