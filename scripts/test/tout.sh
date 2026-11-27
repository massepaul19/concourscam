#!/usr/bin/env bash
# Lance tous les tests de candidature-service avec un seul mot de passe à saisir.
set -uo pipefail
d="$(dirname "$0")"
if [ -z "${PW:-}" ]; then
  read -r -s -p "Mot de passe des comptes de test : " PW
  echo
  export PW
fi
rc=0
"$d/candidature.sh" || rc=1
"$d/pieces.sh" || rc=1
"$d/repartition.sh" || rc=1
exit "$rc"
