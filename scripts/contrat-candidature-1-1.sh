#!/usr/bin/env bash
# Passe le contrat candidature-service de la version 1.0 à 1.1 :
# statuts PAYEE, VALIDEE, REJETEE et routes de validation et de rejet par l'agent.
# Chaque remplacement est vérifié avant écriture : si un texte attendu manque, rien n'est modifié.
set -eu
cd "$(dirname "$0")/.."
python3 - <<'EOF'
p = 'contracts/openapi/candidature-service.yaml'
s = open(p).read()

def une_fois(a, b):
    global s
    assert s.count(a) == 1, "texte introuvable ou en double : " + a[:60]
    s = s.replace(a, b)

une_fois("  version: 1.0.0\n", "  version: 1.1.0\n")

une_fois(
"        non modifiable.\n      enum: [BROUILLON, SOUMISE]\n      example: BROUILLON\n",
"""        non modifiable. `PAYEE` : frais payés (événement `paiement.confirme`).
        `VALIDEE` : dossier accepté par un agent. `REJETEE` : dossier refusé
        par un agent, avec un motif. `VALIDEE` et `REJETEE` sont définitifs.
      enum: [BROUILLON, SOUMISE, PAYEE, VALIDEE, REJETEE]
      example: BROUILLON

    RejetRequete:
      type: object
      required: [motif]
      additionalProperties: false
      properties:
        motif:
          type: string
          minLength: 10
          maxLength: 500
          description: Raison du rejet, visible du candidat.
          example: L'acte de naissance fourni est illisible.

    DecisionDossier:
      type: object
      required: [id, numero, statut, decideLe]
      properties:
        id:
          type: string
          format: uuid
        numero:
          type: string
          example: CC-2027-000123
        statut:
          $ref: "#/components/schemas/StatutCandidature"
        decideLe:
          type: string
          format: date-time
        motifRejet:
          type: string
          description: Présent seulement si le statut est `REJETEE`.
""")

NOUVELLES_ROUTES = """
  /api/candidatures/{candidatureId}/validation:
    post:
      operationId: validerCandidature
      summary: Valider un dossier
      description: |
        **Accès : agent** de l'établissement du concours (sinon `404`).
        Le dossier passe à `VALIDEE`, état définitif, et l'événement
        `dossier.valide` est publié.
        Erreurs : `409 PAIEMENT_REQUIS` (statut `SOUMISE`, frais non payés),
        `409 STATUT_INVALIDE` (`BROUILLON`, `VALIDEE` ou `REJETEE`).
        Règle provisoire : seul un dossier `PAYEE` peut être validé.
      x-roles: [agent]
      parameters:
        - name: candidatureId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      responses:
        '200':
          description: Dossier validé.
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/DecisionDossier"
        '401':
          $ref: "./common.yaml#/components/responses/NonAuthentifie"
        '403':
          $ref: "./common.yaml#/components/responses/AccesRefuse"
        '404':
          $ref: "./common.yaml#/components/responses/Introuvable"
        '409':
          $ref: "./common.yaml#/components/responses/Conflit"
        '500':
          $ref: "./common.yaml#/components/responses/ErreurInterne"

  /api/candidatures/{candidatureId}/rejet:
    post:
      operationId: rejeterCandidature
      summary: Rejeter un dossier
      description: |
        **Accès : agent** de l'établissement du concours (sinon `404`).
        Le dossier passe à `REJETEE`, état définitif, avec un motif que le
        candidat peut lire. Possible depuis `SOUMISE` ou `PAYEE`
        (`409 STATUT_INVALIDE` sinon). Le remboursement d'un dossier déjà payé
        n'est pas traité dans cette version.
      x-roles: [agent]
      parameters:
        - name: candidatureId
          in: path
          required: true
          schema:
            type: string
            format: uuid
      requestBody:
        required: true
        content:
          application/json:
            schema:
              $ref: "#/components/schemas/RejetRequete"
      responses:
        '200':
          description: Dossier rejeté.
          content:
            application/json:
              schema:
                $ref: "#/components/schemas/DecisionDossier"
        '400':
          $ref: "./common.yaml#/components/responses/RequeteInvalide"
        '401':
          $ref: "./common.yaml#/components/responses/NonAuthentifie"
        '403':
          $ref: "./common.yaml#/components/responses/AccesRefuse"
        '404':
          $ref: "./common.yaml#/components/responses/Introuvable"
        '409':
          $ref: "./common.yaml#/components/responses/Conflit"
        '500':
          $ref: "./common.yaml#/components/responses/ErreurInterne"
"""
une_fois("\ncomponents:\n", NOUVELLES_ROUTES + "\ncomponents:\n")
open(p, 'w').write(s)

r = 'contracts/README.md'
t = open(r).read()
a = "27 tests, voir `docs/rapport-candidature-service.md` |"
assert t.count(a) == 1, "ligne du README introuvable"
t = t.replace(a, "27 tests, voir `docs/rapport-candidature-service.md`. Contrat 1.1 écrit (statuts payée, validée, rejetée ; validation et rejet par l'agent), code à faire |")
open(r, 'w').write(t)
print("contrat candidature-service passé en 1.1")
EOF
