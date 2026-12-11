"""Génère le diagramme de classes détaillé du back (Mermaid), avec attributs et relations,
à partir des sources Java (équivalent d'un export de diagramme IntelliJ, toujours à jour).

Usage : python3 scripts/gen_uml_detaille.py <repas|bienetre|coach|tout> <sortie.mmd>
Rendu : npx @mermaid-js/mermaid-cli -i <sortie.mmd> -o <sortie.png> -c docs/uml/style-sombre.json -C docs/uml/style-sombre.css -s 3 -b "#2b2d30"
("tout" met les 73 classes dans un seul schéma : exhaustif mais illisible, les groupes sont plus clairs.)
"""
import collections
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "backend", "src", "main", "java",
                    "fr", "epita", "equipe", "itadaki")
IGNORED_FIELDS = {"log", "serialVersionUID"}

classes = {}
for dirpath, _, files in os.walk(ROOT):
    for f in sorted(files):
        if not f.endswith(".java"):
            continue
        src = open(os.path.join(dirpath, f), encoding="utf-8").read()
        src = re.sub(r"/\*.*?\*/", "", src, flags=re.S)
        src = re.sub(r"//.*", "", src)
        m = re.search(r"\b(class|record|enum|interface)\s+(\w+)(?:<[^>]*>)?([^{]*)\{", src)
        if m:
            classes[m.group(2)] = dict(kind=m.group(1), head=m.group(3), src=src, start=m.end())
names = set(classes)

GROUPES = {
    "repas": "MealController MealService MealMapper MealRepository MealSummaryView Meal Analysis Ingredient "
             "AnalysisSource NutritionTotals NutritionCalculator MealBalance DishAnalyzer SpringAiDishAnalyzer "
             "AiDishAnalysis AiIngredient DishPhoto PhotoStorage FileSystemPhotoStorage MealResponse "
             "AnalysisResponse IngredientResponse MealSummaryResponse CorrectionRequest IngredientRequest "
             "ReanalyzeRequest".split(),
    "bienetre": "StatsController StatsService DailyStatsResponse GoalController GoalService UserGoal "
                "UserGoalRepository GoalRequest GoalResponse HydrationController HydrationService "
                "HydrationRepository HydrationLog HydrationRequest HydrationResponse WeightController "
                "WeightService WeightRepository WeightEntry WeightRequest WeightEntryResponse "
                "ChallengeController ChallengeService ChallengeResponse WeeklyChallengesResponse".split(),
    "coach": "CoachController CoachAssistant SpringAiCoachAssistant CoachTools CoachRequest CoachResponse "
             "CoachTurn StatsService GoalService HydrationService WeightService ChallengeService".split(),
}
groupe = sys.argv[1]
selection = set(GROUPES[groupe]) if groupe in GROUPES else names


def mermaid_type(t):
    t = re.sub(r"\s+", " ", t.strip()).replace("<", "~").replace(">", "~")
    return t.replace("[]", "Array")  # Mermaid n'accepte pas les crochets


def split_top_level(text):
    parts, depth, cur = [], 0, ""
    for ch in text:
        depth += ch == "<"
        depth -= ch == ">"
        if ch == "," and depth == 0:
            parts.append(cur)
            cur = ""
        else:
            cur += ch
    if cur.strip():
        parts.append(cur)
    return parts


def members(name):
    c = classes[name]
    src = c["src"]
    out = []  # (type, field)
    if c["kind"] == "record":
        comp = re.search(r"record\s+%s(?:<[^>]*>)?\s*\((.*?)\)\s*(?:implements[^{]*)?\{" % name, src, re.S)
        raw = comp.group(1) if comp else ""
        # retire les annotations, y compris celles dont le texte contient des virgules ou des parenthèses
        raw = re.sub(r'@\w+\s*\((?:"(?:[^"\\]|\\.)*"|[^()"])*\)', "", raw)
        raw = re.sub(r"@\w+", "", raw)
        for part in split_top_level(raw):
            part = part.strip()
            t, _, n = part.rpartition(" ")
            if n:
                out.append((t.strip(), n))
    elif c["kind"] == "enum":
        body = src[c["start"]:]
        consts = body.split(";")[0] if ";" in body else body.split("}")[0]
        for const in re.findall(r"^\s*([A-Z][A-Z0-9_]*)\s*(?:\(|,|$)", consts, re.M):
            out.append((None, const))
    elif c["kind"] == "class":
        # champs de premier niveau uniquement : on ignore le contenu des méthodes
        depth, top = 0, ""
        for ch in src[c["start"]:]:
            if ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth < 0:
                    break
            elif depth == 0:
                top += ch
        for m in re.finditer(r"(?:private|protected|public)\s+(?:static\s+)?(?:final\s+)?([\w<>,\[\]? ]+?)\s+(\w+)\s*(?:=[^;]*)?;", top):
            out.append((m.group(1), m.group(2)))
    return [(t, n) for t, n in out if n not in IGNORED_FIELDS]


out = ["classDiagram", "    direction TB"]
edges, seen = [], set()
for name in sorted(selection):
    c = classes[name]
    out.append(f"    class {name} {{")
    stereo = {"interface": "interface", "enum": "enumeration", "record": "record"}.get(c["kind"])
    if stereo:
        out.append(f"        <<{stereo}>>")
    # les services « voisins » du groupe coach sont affichés sans leurs attributs
    for t, n in ([] if (groupe == "coach" and name in {"StatsService", "GoalService", "HydrationService", "WeightService", "ChallengeService"}) else members(name)):
        out.append(f"        {mermaid_type(t) + ' ' if t else ''}{n}")
        if t:
            for ref in set(re.findall(r"\b([A-Z]\w+)\b", t)) & selection - {name}:
                many = bool(re.search(r"(List|Set|Collection)<", t))
                edges.append((name, ref, n, many))
    out.append("    }")
for name, c in sorted((n, classes[n]) for n in selection):
    for kw in ("extends", "implements"):
        m = re.search(r"\b%s\s+([\w<>, ]+?)(?=\bimplements\b|$)" % kw, c["head"])
        if m:
            for ref in set(re.findall(r"\b([A-Z]\w+)\b", m.group(1))) & selection:
                out.append(f"    {name} ..|> {ref}" if kw == "implements" or classes[ref]["kind"] == "interface" else f"    {name} --|> {ref}")
for a, b, label, many in edges:
    if (a, b) in seen:
        continue
    seen.add((a, b))
    out.append(f'    {a} "1" --> "*" {b} : {label}' if many else f"    {a} --> {b} : {label}")
open(sys.argv[2], "w", encoding="utf-8").write("\n".join(out) + "\n")
print(len(classes), "classes,", len(edges), "relations")
