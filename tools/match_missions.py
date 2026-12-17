"""Match Atlas and Databank missions to the Shipmind story index and derive documented relations.

Run from the project root: python tools/match_missions.py. Writes data/story/mission-map.json.
Matching uses normalized names plus chapter numbers. List positions are compared only afterwards
as corroboration and never create or reject a match.
"""
import difflib
import glob
import hashlib
import json
import re
import unicodedata
from pathlib import Path

data = Path(__file__).resolve().parents[1] / "data"
inputs = ["story/chapters.json", "story/missions.json", "atlas/catalog.json", "databank/missions.json"]
raw = {name: (data / name).read_bytes().replace(b"\r\n", b"\n") for name in inputs}


def load(name):
    return json.loads(raw[name].decode("utf8"))


def norm(text):
    text = unicodedata.normalize("NFKD", text).encode("ascii", "ignore").decode().lower().replace("&", " and ")
    return " ".join(re.sub(r"[^a-z0-9 ]", " ", text.replace("'", "")).split())


chapters = {c["id"]: c["number"] for c in load("story/chapters.json")}
story = load("story/missions.json")
main = sorted((m for m in story if not m["optional"]), key=lambda m: (chapters[m["chapterId"]], m["order"]))
position = {m["id"]: i + 1 for i, m in enumerate(main)}
for m in story:
    m["chapterNumber"] = chapters[m["chapterId"]]
sources = {
    "atlas": [r for r in load("atlas/catalog.json") if r["id"].startswith("atlas:missions:")],
    "databank": load("databank/missions.json"),
}

matches, unmatched, conflicts = [], [], []
exact = {}  # external id -> shipmind id
for source, rows in sources.items():
    for row in rows:
        name, chapter = norm(row["name"]), row.get("chapterNumber")
        same = [m for m in story if norm(m["title"]) == name]
        # A missing chapter is no contradiction: a unique exact title then suffices.
        if len(same) == 1 and same[0]["chapterNumber"] == (chapter or same[0]["chapterNumber"]):
            m = same[0]
            evidence = ["name", "chapter" if chapter else "uniqueTitle"]
            if source == "atlas" and row["order"] == position.get(m["id"]):
                evidence.append("order")
            matches.append(dict(mission=m["id"], source=source, id=row["id"], status="exact", evidence=evidence))
            exact[row["id"]] = m["id"]
            continue
        if same:
            conflicts.append(dict(kind="chapter", ids=[row["id"]] + [m["id"] for m in same],
                                  detail="Gleicher Name, abweichendes Kapitel %s / %s" % (
                                      chapter, ", ".join(str(m["chapterNumber"]) for m in same))))
        scored = sorted(((difflib.SequenceMatcher(None, name, norm(m["title"])).ratio(), m["id"]) for m in story
                         if m["chapterNumber"] == chapter), reverse=True)
        best = [s for s in scored if s[0] >= 0.85]
        if len(best) == 1 or (len(best) > 1 and best[0][0] - best[1][0] > 0.05):
            ratio, mission = best[0]
            matches.append(dict(mission=mission, source=source, id=row["id"], status="uncertain",
                                evidence=["nameVariant", "chapter"], similarity=round(ratio, 3)))
            conflicts.append(dict(kind="spelling", ids=[mission, row["id"]],
                                  detail="Schreibweise weicht ab: %s / %s" % (
                                      next(m["title"] for m in story if m["id"] == mission), row["name"])))
        else:
            unmatched.append(dict(source=source, id=row["id"], name=row["name"], chapterNumber=chapter,
                                  reason="Kein Shipmind-Titel mit gleichem oder eindeutig ähnlichem Namen im Kapitel"))

for source, rows in sources.items():
    known = {r["id"] for r in rows}
    covered = {x["mission"] for x in matches if x["source"] == source and x["id"] in known}
    missing = [m["id"] for m in story if m["id"] not in covered]
    if missing:
        conflicts.append(dict(kind="missingInSource", ids=missing, detail="Nicht in %s enthalten" % source))

# Relations: only Databank facts between exactly matched missions.
bank = {r["id"]: r for r in sources["databank"]}
by_name = {norm(r["name"]): r["id"] for r in sources["databank"]}
edges = {}
for row in sources["databank"]:
    for key, forward in (("unlocks", True), ("unlockedBy", False)):
        for name in row.get(key, []):
            other = by_name.get(norm(name))
            if other is None or other not in exact or row["id"] not in exact:
                conflicts.append(dict(kind="unresolved", ids=[row["id"]], detail="%s: %s nicht eindeutig zuordenbar" % (key, name)))
                continue
            a, b = (row["id"], other) if forward else (other, row["id"])
            edge = edges.setdefault((a, b), dict(sources=set(), evidence=set()))
            edge["sources"].add(row["id"])
            edge["evidence"].add(key)
relations = []
for (a, b), edge in sorted(edges.items()):
    disputed = [x for x, key, other in ((b, "unlockedBy", a), (a, "unlocks", b))
                if bank[x].get(key) and norm(bank[other]["name"]) not in map(norm, bank[x][key])]
    if disputed:
        conflicts.append(dict(kind="relation", ids=[exact[a], exact[b]], detail="Einseitige Angabe widerspricht der Gegenliste"))
    if position.get(exact[a], 0) > position.get(exact[b], 1 << 30):
        conflicts.append(dict(kind="order", ids=[exact[a], exact[b]], detail="Freischaltung zeigt auf frühere Listenposition"))
    relations.append(dict(type="unlocks", **{"from": exact[a]}, to=exact[b], sources=sorted(edge["sources"]),
                          evidence=sorted(edge["evidence"]), status="disputed" if disputed else "documented"))

graph = {}
for r in relations:
    if r["status"] == "documented":
        graph.setdefault(r["from"], []).append(r["to"])
state, cycle = {}, set()


def visit(node, stack):
    state[node] = 1
    for nxt in graph.get(node, []):
        if state.get(nxt) == 1:
            cycle.update(stack[stack.index(nxt):] if nxt in stack else [nxt])
        elif not state.get(nxt):
            visit(nxt, stack + [nxt])
    state[node] = 2


for node in list(graph):
    if not state.get(node):
        visit(node, [node])
if cycle:
    conflicts.append(dict(kind="cycle", ids=sorted(cycle), detail="Zyklische Freischaltung"))

# Locations: exact place names from Databank facts with a unique canonical Open GTA 6 Map point.
points = [p for f in sorted(glob.glob(str(data / "open-map" / "points-*.json")))
          for p in json.loads(Path(f).read_text(encoding="utf8")) if not p.get("sameAs")]
areas = {a.strip().casefold() for p in points for a in (p.get("area") or "").split(",")} | {"leonida"}
locations = []
for row in sources["databank"]:
    if row["id"] not in exact or "location" not in row:
        continue
    for part in row["location"].split(";"):
        name = part.split(",")[0].strip().casefold()
        if name in areas:
            conflicts.append(dict(kind="location", ids=[exact[row["id"]]], detail="Nur Gebiet angegeben: " + part.strip()))
            continue
        found = [p for p in points if p["name"].casefold() == name]
        if len(found) > 1 or (found and "," in part):
            found = [p for p in found if p.get("area") and any(a.strip() in part for a in p["area"].split(","))]
        if len(found) == 1:
            locations.append(dict(mission=exact[row["id"]], location=found[0]["id"], sources=[row["id"]],
                                  evidence="Ortsname %s; Gebiet passend oder nicht angegeben" % found[0]["name"]))
        else:
            conflicts.append(dict(kind="location", ids=[exact[row["id"]]],
                                  detail="Ort ohne eindeutigen Kartenpunkt: %s (%d Kandidaten)" % (part.strip(), len(found))))


def count(source, status):
    return sum(1 for x in matches if x["source"] == source and x["status"] == status)


summary = {s: dict(rows=len(rows), exact=count(s, "exact"), uncertain=count(s, "uncertain"),
                   unmatched=sum(1 for x in unmatched if x["source"] == s)) for s, rows in sources.items()}
summary.update(shipmind=len(story),
               shipmindEnriched=len({x["mission"] for x in matches if x["status"] == "exact"}),
               shipmindWithoutExactMatch=sorted({m["id"] for m in story} - {x["mission"] for x in matches if x["status"] == "exact"}),
               relations=sum(1 for r in relations if r["status"] == "documented"),
               disputedRelations=sum(1 for r in relations if r["status"] == "disputed"),
               locations=len(locations), cycles=len(cycle))
result = dict(schemaVersion=1, generator="tools/match_missions.py",
              method="Normalisierter Name (Kleinschreibung, ohne Akzente und Satzzeichen) und gleiches Kapitel = eindeutig. "
                     "Ähnlicher Name (difflib >= 0.85, eindeutig bester Kandidat) im gleichen Kapitel = unsicher, keine Anreicherung. "
                     "Listenposition nur zur Bestätigung. Beziehungen nur aus Databank-Fakten zwischen eindeutig zugeordneten Missionen.",
              inputs={name: hashlib.sha256(raw[name]).hexdigest() for name in inputs},
              summary=summary, matches=matches, unmatched=unmatched, relations=relations,
              locations=locations, conflicts=conflicts)
(data / "story" / "mission-map.json").write_text(json.dumps(result, ensure_ascii=False, indent=1) + "\n", encoding="utf8")
print(json.dumps(summary, ensure_ascii=False, indent=1))
