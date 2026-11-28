menu_ci() {
  command -v gh >/dev/null || { clear; echo "La commande gh n'est pas installée."; pause; return; }
  while :; do
    choisir "CI/CD" "Dernières exécutions" "Détail d'une exécution" "Erreurs d'une exécution" \
      "Relancer la construction des images" "Retour" || return
    case $CHOIX in
      0) lancer gh run list --limit 10 ;;
      1) lancer gh run view ;;
      2) lancer gh run view --log-failed ;;
      3) lancer gh workflow run images.yml ;;
      *) return ;;
    esac
  done
}
