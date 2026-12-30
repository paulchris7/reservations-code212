#!/usr/bin/env python3
import csv
import glob
import os
import statistics
import xml.etree.ElementTree as ET
from datetime import datetime, timezone

EXEMPLE_CSV = "metrics/evenements_exemple.csv"
PROJET_CSV = "metrics/evenements_projet02.csv"
JENKINS_BUILDS_DIR = "/var/jenkins_home/jobs/code212-projets-p02/builds"


def parse_iso(ts):
    return datetime.fromisoformat(ts.replace("Z", "+00:00"))


def verifier_exemple():
    print("=== 1. Verification sur le jeu d'exemple (V1 / V2 / V3) ===")
    valides = []
    with open(EXEMPLE_CSV, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            if row["statut"] == "READY" and row["recette_ready_at"]:
                dt_min = (parse_iso(row["recette_ready_at"]) - parse_iso(row["commit_at"])).total_seconds() / 60.0
                valides.append((row["version"], dt_min))
                print(f"  - {row['version']} ({row['statut']}) : delai commit-recette = {dt_min:.1f} min [INCLUSE]")
            else:
                print(f"  - {row['version']} ({row['statut']}) : EXCLUE du delai commit-recette")
    assert len(valides) == 1 and abs(valides[0][1] - 13.0) < 1e-6, "Echec verification V2 = 13 min"
    print(f"  -> Controle OK : V2 = {valides[0][1]:.1f} min | V1 et V3 exclues | Livraisons reussies = {len(valides)}\n")


def exporter_runs_jenkins():
    print("=== 2. Export des runs reels Jenkins (code212-projets-p02) ===")
    rows = []
    build_files = sorted(
        glob.glob(os.path.join(JENKINS_BUILDS_DIR, "*", "build.xml")),
        key=lambda p: int(os.path.basename(os.path.dirname(p)))
    )
    for bf in build_files:
        bnum = int(os.path.basename(os.path.dirname(bf)))
        tree = ET.parse(bf)
        root = tree.getroot()
        ts_ms = int(root.findtext("timestamp", "0"))
        dur_ms = int(root.findtext("duration", "0"))
        result = root.findtext("result", "UNKNOWN")
        phase = "apres_optimisation" if bnum >= 10 else "avant_optimisation"
        start_iso = datetime.fromtimestamp(ts_ms / 1000.0, tz=timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
        end_iso = datetime.fromtimestamp((ts_ms + dur_ms) / 1000.0, tz=timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
        dur_s = round(dur_ms / 1000.0, 2)
        rows.append({
            "build_number": bnum,
            "phase": phase,
            "result": result,
            "start_utc": start_iso,
            "end_utc": end_iso,
            "duration_s": dur_s,
        })
        print(f"  - Build #{bnum:02d} | {phase:18s} | {result:7s} | duree = {dur_s:6.2f} s | debut={start_iso}")

    with open(PROJET_CSV, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=["build_number", "phase", "result", "start_utc", "end_utc", "duration_s"])
        writer.writeheader()
        writer.writerows(rows)

    succes = [r for r in rows if r["result"] == "SUCCESS"]
    echec = [r for r in rows if r["result"] != "SUCCESS"]
    b7 = next((r for r in rows if r["build_number"] == 7), None)
    b10 = next((r for r in rows if r["build_number"] == 10), None)

    print(f"\n=== 3. Synthese DORA observee ({PROJET_CSV}) ===")
    print(f"  - Total builds analyses   : {len(rows)} ({len(succes)} SUCCESS, {len(echec)} FAILURE/bloques)")
    if succes:
        durs = [r["duration_s"] for r in succes]
        print(f"  - Duree mediane (SUCCESS) : {statistics.median(durs):.2f} s | moyenne = {statistics.mean(durs):.2f} s")
        t_first = parse_iso(rows[0]["start_utc"])
        t_last = parse_iso(rows[-1]["end_utc"])
        span_h = max((t_last - t_first).total_seconds() / 3600.0, 1e-6)
        print(f"  - Fenetre observee        : {span_h * 60:.1f} min | Frequence de livraison = {len(succes) / span_h:.2f} livraisons/heure")
    if b7 and b10 and b10["result"] == "SUCCESS":
        gain_s = b7["duration_s"] - b10["duration_s"]
        gain_pct = (gain_s / b7["duration_s"]) * 100.0
        print(f"  - Comparaison a perimetre identique (Chantiers 01+02+03) :")
        print(f"      Avant optimisation (Build #7,  3 conteneurs Maven) : {b7['duration_s']:.2f} s")
        print(f"      Apres optimisation (Build #10, 1 conteneur Maven)  : {b10['duration_s']:.2f} s")
        print(f"      Gain mesure                                        : -{gain_s:.2f} s ({gain_pct:+.1f} %)")


if __name__ == "__main__":
    verifier_exemple()
    exporter_runs_jenkins()
