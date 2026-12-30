#!/usr/bin/env python3
import json
import math
import subprocess
import sys
import time
import urllib.request

DIGEST_STABLE = "127.0.0.1:5000/code212-projets@sha256:10c5876b05c80f1713b9535deb7bbdbb21cd73283661cddff12060ea889875c0"
DIGEST_CANARY = "127.0.0.1:5000/code212-projets@sha256:7063267587667c999a0db259a608772ad0be02f8e71a120ce8e36aad2caad336"

SEUIL_P95_MS = 100.0
SEUIL_ERREUR_PCT = 0.0
NB_REQUETES = 30


def run_cmd(cmd):
    return subprocess.run(cmd, capture_output=True, text=True)


def start_container(name, port, image, version, delay_ms):
    run_cmd(["docker", "rm", "-f", name])
    res = run_cmd([
        "docker", "run", "-d", "--name", name, "-p", f"{port}:8080",
        "-e", f"APP_VERSION={version}",
        "-e", f"SIMULATED_DELAY_MS={delay_ms}",
        image
    ])
    if res.returncode != 0:
        raise RuntimeError(f"Echec demarrage {name}: {res.stderr}")
    for _ in range(20):
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/health", timeout=3) as r:
                if r.status == 200:
                    return
        except Exception:
            time.sleep(0.5)
    raise RuntimeError(f"{name} ne repond pas sur /health")


def percentile(values, p):
    s = sorted(values)
    k = max(0, min(len(s) - 1, math.ceil((p / 100.0) * len(s)) - 1))
    return round(s[k], 2)


def bench(port, n):
    latencies = []
    errors = 0
    t0 = time.perf_counter()
    for _ in range(n):
        req_t0 = time.perf_counter()
        try:
            with urllib.request.urlopen(f"http://127.0.0.1:{port}/health", timeout=5) as r:
                _ = r.read()
                if r.status != 200:
                    errors += 1
        except Exception:
            errors += 1
        latencies.append((time.perf_counter() - req_t0) * 1000.0)
    duree_s = round(time.perf_counter() - t0, 2)
    return {
        "requetes": n,
        "erreurs": errors,
        "taux_erreur_pct": round((errors / n) * 100.0, 2),
        "p50_ms": percentile(latencies, 50),
        "p95_ms": percentile(latencies, 95),
        "max_ms": round(max(latencies), 2),
        "duree_fenetre_s": duree_s,
    }


def main():
    print("=== Chantier 05 : Evaluation locale Stable (V2) vs Degradee (V3) ===")
    print(f"Regle de garde : min_requetes={NB_REQUETES} | p95 <= {SEUIL_P95_MS} ms | taux_erreur == {SEUIL_ERREUR_PCT}%")

    start_container("code212-stable-v2", 18081, DIGEST_STABLE, "v2-stable", 0)
    start_container("code212-canary-v3", 18082, DIGEST_CANARY, "v3-degradee", 350)

    res_v2 = bench(18081, NB_REQUETES)
    res_v3 = bench(18082, NB_REQUETES)

    print(f"\n[V2 stable   - port 18081] req={res_v2['requetes']} | err={res_v2['taux_erreur_pct']}% | p50={res_v2['p50_ms']} ms | p95={res_v2['p95_ms']} ms | max={res_v2['max_ms']} ms | fenetre={res_v2['duree_fenetre_s']} s")
    print(f"[V3 degradee - port 18082] req={res_v3['requetes']} | err={res_v3['taux_erreur_pct']}% | p50={res_v3['p50_ms']} ms | p95={res_v3['p95_ms']} ms | max={res_v3['max_ms']} ms | fenetre={res_v3['duree_fenetre_s']} s")

    v3_ok = (res_v3["p95_ms"] <= SEUIL_P95_MS) and (res_v3["taux_erreur_pct"] <= SEUIL_ERREUR_PCT)
    if not v3_ok:
        print(f"\nALERTE : V3 depasse le seuil (p95={res_v3['p95_ms']} ms > {SEUIL_P95_MS} ms).")
        print("Action automatique : interruption de code212-canary-v3 -> statut V3 = DEPLOY_FAILED")
        run_cmd(["docker", "rm", "-f", "code212-canary-v3"])
        statut_v3 = "DEPLOY_FAILED"
    else:
        statut_v3 = "READY"

    with urllib.request.urlopen("http://127.0.0.1:18081/health", timeout=3) as r:
        v2_status = r.status
        v2_body = r.read().decode("utf-8").strip()

    ps_out = run_cmd(["docker", "ps", "--filter", "name=code212-", "--format", "{{.Names}} ({{.Status}})"]).stdout.strip()
    print(f"Verification V2 maintenue : HTTP {v2_status} | body={v2_body}")
    print("Conteneurs code212 actifs apres decision :")
    print(ps_out)

    rapport = {
        "seuil_p95_ms": SEUIL_P95_MS,
        "seuil_erreur_pct": SEUIL_ERREUR_PCT,
        "min_requetes": NB_REQUETES,
        "v2_stable": res_v2,
        "v3_degradee": res_v3,
        "decision_v3": statut_v3,
        "v2_maintenue_http": v2_status,
        "v2_maintenue_body": v2_body,
    }
    with open("metrics/resultat_canary_v3.json", "w", encoding="utf-8") as f:
        json.dump(rapport, f, indent=2)
    print("\nRapport enregistre dans metrics/resultat_canary_v3.json")


if __name__ == "__main__":
    main()
