# -*- coding: utf-8 -*-
"""One-command reproduction.

--quick : reuse the processed tables in data/ and retrain / re-analyse
--full  : also rebuild the analysis table from the raw Wikivoyage + Wikidata files
"""
from __future__ import annotations

import argparse
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent
PY = sys.executable


def run(script: str, *args):
    cmd = [PY, str(ROOT / script), *args]
    print("\n>>>", " ".join(cmd))
    subprocess.run(cmd, check=True, cwd=ROOT)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--quick", action="store_true", help="skip raw parsing, reuse processed data")
    ap.add_argument("--full", action="store_true", help="rebuild the processed table from raw data")
    args = ap.parse_args()

    if args.full:
        run("src/data/parse_wikivoyage.py")
        run("src/data/extract_wikidata.py")
        run("src/data/match_by_name.py")
        run("src/features/build_dataset.py")
        run("src/data/build_experiences.py")
        run("src/data/build_name_zh.py")

    run("src/models/train.py")
    run("src/models/eval_v4.py")
    run("src/models/explain.py")
    run("src/analysis/insights.py")
    run("src/viz/redraw.py")
    run("src/viz/diagrams.py")
    run("src/planner/agent.py", "--city", "Paris", "--days", "3",
        "--interests", "museum,church,landmark", "--month", "5")
    print("\nAll done. See outputs/figures, outputs/tables and outputs/demo.")


if __name__ == "__main__":
    main()
