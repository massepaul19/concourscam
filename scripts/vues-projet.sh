#!/usr/bin/env bash
# Vues du tableau : une par itération, plus « Mes tâches ». Relançable.
set -euo pipefail
OWNER=massepaul19
REPO=concourscam
NUM=8

PID=$(gh project view "$NUM" --owner "$OWNER" --format json --jq .id)

id_vue() {   # $1 = nom de la vue ; affiche son id si elle existe
  gh api graphql -f query='query($p:ID!){node(id:$p){... on ProjectV2{views(first:100){nodes{id name}}}}}' \
    -f p="$PID" --jq '.data.node.views.nodes[] | "\(.id)\t\(.name)"' \
    | awk -F'\t' -v n="$1" '$2==n{print $1}'
}

vue() {      # $1 = nom, $2 = filtre
  local id etat="="
  id=$(id_vue "$1")
  if [ -z "$id" ]; then
    gh api graphql -f query='mutation($p:ID!,$n:String!){createProjectV2View(input:{projectId:$p,name:$n,layout:BOARD_LAYOUT}){clientMutationId}}' \
      -f p="$PID" -f n="$1" --silent
    id=$(id_vue "$1")
    etat="+"
  fi
  gh api graphql -f query='mutation($v:ID!,$f:String!){updateProjectV2View(input:{viewId:$v,filter:$f}){clientMutationId}}' \
    -f v="$id" -f f="$2" --silent
  echo "  $etat $1  [$2]"
}

TITRES=$(gh api "repos/$OWNER/$REPO/milestones?state=all&per_page=100" --jq '.[].title' | sort -V)
while IFS= read -r titre; do
  vue "${titre%% :*}" "milestone:\"$titre\""
done <<< "$TITRES"
vue "Mes tâches" "assignee:@me"
