menu_tests() {
  local f fichiers noms
  while :; do
    fichiers=(); noms=()
    for f in scripts/test/*.sh; do
      case "${f##*/}" in lib.sh|tout.sh|charger-donnees.sh) continue ;; esac
      fichiers+=("$f"); noms+=("${f##*/}")
    done
    choisir "Tests" "${noms[@]}" "Tous (tout.sh)" "Retour" || return
    if [ "$CHOIX" -lt "${#fichiers[@]}" ]; then lancer "${fichiers[$CHOIX]}"
    elif [ "$CHOIX" -eq "${#fichiers[@]}" ]; then lancer scripts/test/tout.sh
    else return; fi
  done
}
