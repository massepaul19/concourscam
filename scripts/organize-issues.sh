#!/usr/bin/env bash
# Range les tâches dans des jalons par itération. Relançable.
set -uo pipefail
R=massepaul19/concourscam
M0="Itération 0 : socle et documentation"
M1="Itération 1 : concours-service"
M2="Itération 2 : candidature et paiement"
M3="Itération 3 : délibération, résultats, notifications"
M9="Plus tard : Kubernetes et charge"
EXIST=$(gh api "repos/$R/milestones?state=all" --jq '.[].title')
for m in "$M0" "$M1" "$M2" "$M3" "$M9"; do
  grep -Fxq -- "$m" <<< "$EXIST" || gh api "repos/$R/milestones" -f title="$m" >/dev/null && echo "jalon : $m"
done
a() { m="$1"; shift; for n in "$@"; do gh issue edit "$n" -R "$R" --milestone "$m" >/dev/null && echo "  #$n"; done; }
a "$M0" 1 2 3 4 5 6
a "$M1" 7 8 14 15 16 17 18 19 21 22
a "$M2" 9 10 20
a "$M3" 11 12 13
a "$M9" 23 24
gh issue close 1 -R "$R" --comment "Guide écrit : docs/guide-ci-tunnel.pdf" >/dev/null && echo "#1 fermée"
