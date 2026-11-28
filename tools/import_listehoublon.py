#!/usr/bin/env python3
"""Converts the listehoublon.fr hop data set into the BrewOS catalogue format.

Data set: https://listehoublon.fr/donnees/ (CC BY 4.0, credit "listehoublon.fr").
Nothing is corrected, completed or estimated: a value the file does not give is left out.

    python -X utf8 tools/import_listehoublon.py <listehoublon-varietes.json> --collected-on AAAA-MM-JJ

Then review the differences, run the tests and update the fingerprint in OpenHopsTest.
"""

import argparse
import datetime
import hashlib
import json
import pathlib

OUTPUT = pathlib.Path(__file__).resolve().parents[1] / "data/src/main/assets/catalog/open-hops-listehoublon.json"
LICENCE_URL = "https://creativecommons.org/licenses/by/4.0/deed.fr"
PAGE_PREFIX = "https://listehoublon.fr/les-houblons/"

# Blends, former names and varieties found in no register, as flagged by the data set.
EXCLUDED_STATUS = "douteuse ou renommage"
# Already in the BrewOS catalogue from the manufacturer's own documents.
ALREADY_IN_CATALOGUE = {"citra", "mosaic", "magnum"}
RANGES = {
    "alphaAcidPercent": "acides_alpha_pct",
    "betaAcidPercent": "acides_beta_pct",
    "cohumulonePercentOfAlpha": "cohumulone_pct_alpha",
    "totalOilMlPer100g": "huiles_totales_ml_100g",
}


def ranges_of(variety):
    result = {}
    for field, source_field in RANGES.items():
        published = (variety.get("chimie") or {}).get(source_field) or {}
        bounds = {key: published[key] for key in ("min", "max") if published.get(key) is not None}
        if bounds:
            result[field] = bounds
    return result


def notes_of(variety):
    status = variety.get("statut_reference") or "non renseigné"
    parts = [
        "Plages indicatives publiées par listehoublon.fr, qui les reprend de fiches d'obtenteurs et de "
        "négociants ; BrewOS ne les a pas recontrôlées. Deux bornes égales : le fichier ne donne qu'une valeur. "
        "L'acide alpha réel dépend du lot : se fier à l'étiquette.",
        f"Statut indiqué par la source : {status}.",
    ]
    if variety.get("avertissement"):
        parts.append(f"Avertissement de la source : {variety['avertissement']}")
    return " ".join(parts)


def convert(data, collected_on):
    updated = data["meta"]["derniere_mise_a_jour_des_donnees"][:10]
    sources, hops = {}, []
    left_out = {"doubtful": 0, "already in the catalogue": 0, "no value": 0}
    for variety in sorted(data["varietes"], key=lambda v: v["slug"]):
        slug = variety["slug"]
        if variety.get("statut_reference") == EXCLUDED_STATUS:
            left_out["doubtful"] += 1
            continue
        if slug in ALREADY_IN_CATALOGUE:
            left_out["already in the catalogue"] += 1
            continue
        ranges = ranges_of(variety)
        if not ranges:
            left_out["no value"] += 1
            continue
        if not variety["url"].startswith(PAGE_PREFIX):
            raise SystemExit(f"Unexpected page address: {variety['url']}")
        source_id = f"src.listehoublon.{slug}"
        sources[source_id] = {
            "title": f"listehoublon.fr : {variety['nom']}",
            "reliability": "indicative",
            "reference": (
                f"Jeu de données des variétés de houblon, mis à jour le {updated}, licence CC BY 4.0 "
                f"({LICENCE_URL}). Adapté par BrewOS : seuls certains champs sont repris."
            ),
            "url": variety["url"],
            "collectedOn": collected_on,
        }
        hop = {"id": f"hop.listehoublon.{slug}", "name": variety["nom"]}
        if variety.get("pays"):
            hop["origin"] = ", ".join(variety["pays"])
        hop.update(ranges)
        descriptors = ((variety.get("aromes") or {}).get("descripteurs") or "").strip()
        hop["aromaDescriptors"] = [descriptors] if descriptors else []
        hop["sourceIds"] = [source_id]
        hop["dataNotes"] = notes_of(variety)
        hops.append(hop)
    catalog = {
        "schemaVersion": 1,
        "catalogVersion": f"{collected_on}.1",
        "sources": sources,
        "malts": [],
        "hops": hops,
        "yeasts": [],
        "additives": [],
        "waterProfiles": [],
        "styles": [],
    }
    return catalog, left_out


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("input", type=pathlib.Path)
    parser.add_argument("--collected-on", required=True, type=datetime.date.fromisoformat)
    arguments = parser.parse_args()
    raw = arguments.input.read_bytes()
    data = json.loads(raw)
    catalog, left_out = convert(data, arguments.collected_on.isoformat())
    text = json.dumps(catalog, ensure_ascii=False, indent=1) + "\n"
    OUTPUT.write_bytes(text.encode("utf-8"))
    print(f"input sha256: {hashlib.sha256(raw).hexdigest()}")
    print(f"varieties: {len(data['varietes'])}, imported: {len(catalog['hops'])}, left out: {left_out}")
    print(f"output sha256: {hashlib.sha256(text.encode('utf-8')).hexdigest()}")


if __name__ == "__main__":
    main()
