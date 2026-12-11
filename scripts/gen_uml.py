"""Génère le diagramme de classes du back (Mermaid) à partir des sources Java.
Usage : python3 scripts/gen_uml.py core docs/uml/diagramme-classes-back.mmd
Puis : npx @mermaid-js/mermaid-cli -i docs/uml/diagramme-classes-back.mmd -o docs/uml/diagramme-classes-back.png -s 2 -b white
("core" masque dto, exception et config ; "all" garde tout)."""
import re, os, sys, collections
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "backend", "src", "main", "java", "fr", "epita", "equipe", "itadaki")
classes = {}
for dp, _, fs in os.walk(ROOT):
    for f in fs:
        if not f.endswith(".java"): continue
        src = open(os.path.join(dp, f)).read()
        pkg = os.path.relpath(dp, ROOT); pkg = "racine" if pkg == "." else pkg.replace(os.sep, "_")
        s = re.sub(r"/\*.*?\*/", "", src, flags=re.S); s = re.sub(r"//.*", "", s)
        m = re.search(r"\b(public\s+|final\s+|abstract\s+)*(class|record|enum|interface|@interface)\s+(\w+)([^{]*)\{", s)
        if not m: continue
        kind, name, head = m.group(2), m.group(3), m.group(4)
        classes[name] = dict(pkg=pkg, kind=kind, head=head, src=s)
names = set(classes)
def refs(text): return set(re.findall(r"\b([A-Z]\w+)\b", text)) & names
inherit, deps = [], collections.defaultdict(set)
for n, c in classes.items():
    h = c["head"]
    ext = re.search(r"\bextends\s+([\w<>, ]+?)(\bimplements\b|$)", h)
    imp = re.search(r"\bimplements\s+([\w<>, ]+)", h)
    if ext:
        for r in refs(ext.group(1)): inherit.append((n, r, "ext"))
    if imp:
        for r in refs(imp.group(1)): inherit.append((n, r, "imp"))
    if c["kind"] == "interface" and ext:
        pass
    body = c["src"]
    if c["kind"] == "record":
        comp = re.search(r"record\s+\w+\s*\((.*?)\)\s*(implements[^{]*)?\{", body, re.S)
        deps[n] |= refs(comp.group(1)) if comp else set()
    else:
        for fld in re.findall(r"private\s+(?:final\s+)?(?:static\s+)?([\w<>, ?\[\]]+)\s+\w+\s*(?:=|;)", body): deps[n] |= refs(fld)
        for ctor in re.findall(r"\b%s\s*\(([^)]*)\)\s*\{" % n, body): deps[n] |= refs(ctor)
    deps[n].discard(n)
skip_target = {"dto", "exception"}
def layer(n): return classes[n]["pkg"]
layers_order = ["controller","service","repository","entity","ai","mapper","dto","exception","config","storage","racine"]
detail = sys.argv[1] if len(sys.argv) > 1 else "all"
HIDE = {"dto","exception","config","racine"} if detail == "core" else set()
out = ["classDiagram", "    direction TB"]
for pkg in sorted({c["pkg"] for c in classes.values()}, key=lambda p: layers_order.index(p) if p in layers_order else 99):
    if pkg in HIDE: continue
    out.append(f"    namespace {pkg} {{")
    for n, c in sorted(classes.items()):
        if c["pkg"] != pkg: continue
        out.append(f"        class {n} {{")
        st = {"interface": "interface", "enum": "enumeration", "record": "record", "@interface": "annotation"}.get(c["kind"])
        if st: out.append(f"            <<{st}>>")
        out.append("        }")
    out.append("    }")
for a, b, k in inherit:
    if layer(a) in HIDE or layer(b) in HIDE: continue
    out.append(f"    {a} ..|> {b}" if k == "imp" or classes[b]["kind"] == "interface" else f"    {a} --|> {b}")
seen = set()
for a, targets in sorted(deps.items()):
    for b in sorted(targets):
        if (layer(b) in skip_target and detail != "full") or layer(a) in skip_target: continue
        if layer(a) in {"racine","config"}: continue
        if (a, b) in seen or any((a == x and b == y) for x, y, _ in inherit): continue
        seen.add((a, b)); out.append(f"    {a} --> {b}")
open(sys.argv[2], "w").write("\n".join(out) + "\n")
print(len(classes), "classes,", len(seen), "dépendances,", len(inherit), "héritages")
