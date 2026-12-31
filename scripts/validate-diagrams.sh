#!/usr/bin/env bash
set -euo pipefail

plantuml -checkonly x_bank-core/*.puml
python3 scripts/ci-governance-checks.py --check-puml-sync
