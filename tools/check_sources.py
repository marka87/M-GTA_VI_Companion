"""Compares the recorded source revisions in data/*/manifest.json with the public upstream state.

Read-only: changes nothing. A difference means: review the upstream change, rerun the matching
import tool (import_atlas.py, import_databank.py, match_missions.py, translations.py), then
build_pack.py. See docs/DATA_UPDATES.md.

  python -I tools/check_sources.py
"""
import hashlib, json, os, subprocess, sys, urllib.request

DATA = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "data")
AGENT = {"User-Agent": "M-GTA-VI-Companion-data-check"}


def load(path):
    with open(os.path.join(DATA, path), encoding="utf-8") as f:
        return json.load(f)


def fetch(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=30) as r:
        return r.read()


def main():
    changed = 0
    for path in ("open-map/manifest.json", "story/manifest.json"):
        m = load(path)
        head = subprocess.run(["git", "ls-remote", m["upstreamRepo"], "HEAD"], capture_output=True, text=True,
                              check=True).stdout.split()[0]
        same = head == m["upstreamCommit"]
        changed += not same
        print("%-10s %s %s" % (m["sourceId"], "unverändert" if same else "NEU " + head, m["upstreamCommit"][:12]))
    atlas = load("atlas/manifest.json")
    for name, f in sorted(atlas["files"].items()):
        same = hashlib.sha256(fetch(f["url"])).hexdigest() == f["sha256"]
        changed += not same
        print("atlas/%-12s %s" % (name, "unverändert" if same else "GEÄNDERT"))
    group = json.loads(fetch(load("databank/manifest.json")["group"]))
    known = {r["id"].split(":")[-1] for r in load("databank/missions.json")}
    listed = {e["id"].split("/")[1] for e in group["entities"]}
    same = known == listed
    changed += not same
    print("databank   %s (%d Missionen, neu %d, entfernt %d)" % ("unverändert" if same else "GEÄNDERT",
          len(listed), len(listed - known), len(known - listed)))
    print("Ergebnis:", "keine neuen Quellstände" if not changed else "%d Quellen prüfen" % changed)
    return 1 if changed else 0


if __name__ == "__main__":
    sys.exit(main())
