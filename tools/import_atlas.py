"""Rebuild the reviewed Atlas snapshot from pinned JSON files in a local directory."""
import hashlib
import json
import sys
from pathlib import Path

data = Path(__file__).resolve().parents[1] / "data"
source = Path(sys.argv[1])
dest = data / "atlas"
links = json.loads(Path(__file__).with_name("atlas-links.json").read_text())
manifest = json.loads((dest / "manifest.json").read_text(encoding="utf8"))
types = {
    "sports": "Sportwagen", "super": "Supersportwagen", "sedan": "Limousinen",
    "sports-classic": "Sportklassiker", "muscle": "Muscle-Cars", "cycle": "Fahrräder",
    "boat": "Boote", "motorcycle": "Motorräder", "plane": "Flugzeuge", "suv": "SUV",
    "helicopter": "Hubschrauber", "coupe": "Coupés", "off-road": "Geländewagen",
    "utility": "Nutzfahrzeuge", "commercial": "Gewerbefahrzeuge", "military": "Militär",
    "emergency": "Einsatzfahrzeuge", "industrial": "Industrie", "service": "Service",
    "pickup": "Pick-ups", "van": "Transporter", "garage": "Garagen", "safehouse": "Verstecke",
    "pistol": "Pistolen", "revolver": "Revolver", "shotgun": "Schrotflinten",
    "thrown": "Wurfwaffen", "launcher": "Werfer", "equipment": "Ausrüstung",
    "machine-gun": "Maschinengewehre", "assault-rifle": "Sturmgewehre", "melee": "Nahkampf",
    "sniper-rifle": "Scharfschützengewehre", "smg": "Maschinenpistolen",
    "tactical-rifle": "Taktische Gewehre", "Collectible Card Sets": "Sammelkartensets",
    "Street Art and Murals": "Straßenkunst", "Exploration Collections": "Erkundung",
    "WAiNK Locations": "WAiNK-Orte", "Discovered Styles": "Entdeckte Stile",
    "player": "Spieler", "combat": "Kampf", "screen_filter": "Bildfilter",
    "environment": "Umgebung", "vehicle": "Fahrzeuge",
}
methods = {"reward": "Belohnung", "purchase": "Kauf", "spawn": "Fund",
           "theft": "Diebstahl", "mission": "Mission"}


def project(dataset, row):
    key = dataset + ":" + (row.get("slug") or row["id"])
    kind = next((row.get(k) for k in ("class", "property_type", "type_label",
                 "interior_type", "category_label", "category") if row.get(k)), None)
    acquisition = [methods[a["method"]] + (" · " + a["detail"] if a.get("detail") else "")
                   for a in row.get("acquisition", [])]
    requires = row.get("unlock_requirement") or row.get("unlock") or ", ".join(row.get("requires", []))
    result = dict(id="atlas:" + key, name=row["name"], type=types.get(kind, kind),
                  manufacturer=row.get("manufacturer"), price=row.get("price"),
                  reportedParkingSpots=row.get("vehicle_capacity"), requires=requires,
                  acquisition="\n".join(acquisition), location=row.get("neighbourhood"),
                  hint=row.get("access") or row.get("target") or row.get("effect"),
                  locationIds=links.pop(key, None), sources=row.get("sources") or [row["unlock_source"]],
                  confidence=row.get("confidence") or row["status"],
                  last_verified=row.get("last_verified") or row["last_checked"])
    # Phase 4: structured fields only, never prose, images or coordinates.
    if dataset == "missions":
        result.update(order=row["order"], chapterNumber=int(row["strand"].split(":")[0].split()[-1]),
                      objectives=[dict(text=o["text"], optional=o["optional"], sources=o["sources"])
                                  for o in row.get("objectives") or []] or None)
    elif dataset == "cheats":
        result.update(sequence=" ".join(row["sequence"]) if row.get("sequence") else None,
                      sequenceSource=row.get("sequence_source"))
    elif dataset == "completion":
        result.update(order=row["order"], weightPercent=row["weight_percent"], targetCount=row["target_count"],
                      targetTotal=row["target_total"], requiresAll=row["requires_everything"])
    if not result["name"] or not all(result["sources"]):
        raise ValueError(key)
    return {k: v for k, v in result.items() if v is not None and v != ""}


rows = []
for dataset, spec in manifest["files"].items():
    raw = (source / (dataset + ".json")).read_bytes()
    doc = json.loads(raw)
    records = doc[spec["rows_key"]]
    if (hashlib.sha256(raw).hexdigest() != spec["sha256"] or
            doc["licence"]["name"] != manifest["licence"]["name"] or
            len(records) != spec["rows"]):
        raise ValueError("Review updated source: " + dataset)
    rows.extend(project(dataset, r) for r in records)
if links or len({r["id"] for r in rows}) != len(rows):
    raise ValueError("Unresolved references or duplicate IDs")
output = "[" + ",\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + "]\n"
digest = hashlib.sha256(output.encode()).hexdigest()
if digest != manifest["sha256"]:
    raise ValueError("Unexpected projection " + digest)
(dest / "catalog.json").write_bytes(output.encode())
