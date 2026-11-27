#!/usr/bin/env python3
"""Vérifie hors ligne les contrats (contracts/) et les compare aux routes codées dans services/."""
import glob, json, os, re, sys
try:
    import yaml
except ImportError:
    sys.exit("PyYAML absent : sudo apt install python3-yaml")

os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
erreurs = 0
METHODES = ("get", "post", "put", "delete", "patch")


def echec(message):
    global erreurs
    erreurs += 1
    print("  ECHEC", message)


def refs(noeud):
    if isinstance(noeud, dict):
        for cle, val in noeud.items():
            if cle == "$ref" and isinstance(val, str):
                yield val
            else:
                yield from refs(val)
    elif isinstance(noeud, list):
        for val in noeud:
            yield from refs(val)


def ref_valide(ref, fichier, docs):
    chemin, _, pointeur = ref.partition("#")
    cle = os.path.normpath(os.path.join(os.path.dirname(fichier), chemin)) if chemin else fichier
    cible = docs.get(cle)
    if cible is None:
        return False
    for p in [x for x in pointeur.split("/") if x]:
        p = p.replace("~1", "/").replace("~0", "~")
        if not isinstance(cible, dict) or p not in cible:
            return False
        cible = cible[p]
    return True


def normaliser(chemin):
    return (re.sub(r"\{[^}]*\}", "{}", chemin).rstrip("/")) or "/"


# --- 1. Contrats OpenAPI
print("### Contrats OpenAPI")
docs = {}
for f in sorted(glob.glob("contracts/openapi/*.yaml")):
    try:
        docs[os.path.normpath(f)] = yaml.safe_load(open(f, encoding="utf-8"))
    except Exception as e:
        echec(f"{f} : YAML illisible ({e})")

operations = {}
for f, doc in docs.items():
    nom = os.path.basename(f)
    if not isinstance(doc, dict):
        echec(f"{nom} : document vide")
        continue
    mauvais = [r for r in set(refs(doc)) if not ref_valide(r, f, docs)]
    for r in sorted(mauvais):
        echec(f"{nom} : $ref introuvable {r}")
    ids = {}
    ops = set()
    for chemin, item in (doc.get("paths") or {}).items():
        for m, op in (item or {}).items():
            if m not in METHODES:
                continue
            ops.add((m.upper(), normaliser(chemin)))
            oid = (op or {}).get("operationId")
            if oid:
                if oid in ids:
                    echec(f"{nom} : operationId en double {oid}")
                ids[oid] = 1
            elif nom != "common.yaml":
                echec(f"{nom} : {m.upper()} {chemin} sans operationId")
    operations[nom.replace(".yaml", "")] = ops
    print(f"  {nom:32} {len(ops):3} routes, {len(set(refs(doc)))} $ref")

# --- 2. Événements
print("\n### Événements")
for f in sorted(glob.glob("contracts/events/*.json")):
    try:
        json.load(open(f, encoding="utf-8"))
        print(f"  ok  {os.path.basename(f)}")
    except Exception as e:
        echec(f"{f} : JSON invalide ({e})")

# --- 3. Contrat contre code
print("\n### Contrat contre code (routes)")
MAP = re.compile(r'@(Get|Post|Put|Delete|Patch)Mapping(?:\(\s*(?:(?:value|path)\s*=\s*)?"([^"]*)")?')
BASE = re.compile(r'@RequestMapping\(\s*(?:(?:value|path)\s*=\s*)?"([^"]*)"')
for service, ops in sorted(operations.items()):
    if service == "common":
        continue
    code = set()
    for java in glob.glob(f"services/{service}/src/main/java/**/*.java", recursive=True):
        texte = open(java, encoding="utf-8").read()
        if "@RestController" not in texte:
            continue
        entete = texte.split(" class ")[0]
        base = BASE.search(entete)
        base = base.group(1) if base else ""
        for m in MAP.finditer(texte):
            code.add((m.group(1).upper(), normaliser(base + (m.group(2) or ""))))
    if not code:
        print(f"  {service:22} pas de contrôleur codé ({len(ops)} routes au contrat)")
        continue
    manque = sorted(ops - code)
    hors = sorted(code - ops)
    etat = "ok" if not manque and not hors else "ECART"
    print(f"  {service:22} {etat} : {len(ops & code)} routes concordent")
    for m, c in manque:
        print(f"      au contrat, pas codée : {m} {c}")
    for m, c in hors:
        print(f"      codée, pas au contrat : {m} {c}")

print(f"\nBilan : {erreurs} erreur(s) de structure")
sys.exit(1 if erreurs else 0)
