menu_vitrine() {
  while :; do
    choisir "Vitrine : tunnel $(etat tunnel-vitrine)" "Démarrer" "Arrêter" "Journal" "Retour" || return
    case $CHOIX in
      0) lancer tunnel_demarrer ;;
      1) lancer tunnel_arreter ;;
      2) lancer tail -n 50 -f "$TUNNEL_LOG" ;;
      *) return ;;
    esac
  done
}
