"""Rebuild the reviewed GTA 6 Databank mission projection from API responses saved in a local directory.

Expected layout: <dir>/missions.json (GET /api/v1/groups/missions) and <dir>/m/<slug>.json
(GET /api/v1/entities/missions/<slug>). Only short infobox facts are kept, never summaries.
"""
import hashlib
import json
import sys
from pathlib import Path

dest = Path(__file__).resolve().parents[1] / "data" / "databank"
source = Path(sys.argv[1])
manifest = json.loads((dest / "manifest.json").read_text(encoding="utf8"))
licence = "CC BY-SA 4.0 (https://creativecommons.org/licenses/by-sa/4.0/)"
facts = {"chapter": "chapter", "for": "giver", "protagonists": "protagonists", "location": "location",
         "target": "target", "reward": "reward", "reward_content": "rewardContent",
         "reward_abilities": "rewardAbilities", "reward_achievements": "rewardAchievements"}
lists = {"unlocks": "unlocks", "unlockedby": "unlockedBy"}

group = json.loads((source / "missions.json").read_text(encoding="utf8"))
if group["license"] != licence or group["group"]["count"] != len(group["entities"]):
    raise ValueError("Review updated source: group")
rows = []
for listed in group["entities"]:
    slug = listed["id"].split("/")[1]
    doc = json.loads((source / "m" / (slug + ".json")).read_text(encoding="utf8"))
    entity = doc["entity"]
    if doc["license"] != licence or entity["id"] != listed["id"] or not entity["sourceUrl"]:
        raise ValueError("Review updated source: " + slug)
    row = dict(id="databank:missions:" + slug, name=entity["name"], aliases=entity["aliases"] or None,
               confirmed=entity["confirmed"], sourceUrl=entity["sourceUrl"],
               sourceLicense=entity["sourceLicense"], updated=entity["updated"])
    for fact in entity["facts"]:
        if fact["key"] in facts:
            row[facts[fact["key"]]] = fact["value"]
        elif fact["key"] in lists:
            row[lists[fact["key"]]] = [v.strip() for v in fact["value"].split(";")]
    chapter = row.get("chapter", "")
    row["chapterNumber"] = int(chapter.split(":")[0].split()[-1]) if chapter.startswith("Chapter ") else None
    rows.append({k: v for k, v in row.items() if v is not None and v != ""})
if len({r["id"] for r in rows}) != len(rows) or len(rows) != manifest["rows"]:
    raise ValueError("Duplicate IDs or changed row count")
output = "[" + ",\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + "]\n"
digest = hashlib.sha256(output.encode()).hexdigest()
if digest != manifest["sha256"]:
    raise ValueError("Unexpected projection " + digest)
(dest / "missions.json").write_bytes(output.encode())
