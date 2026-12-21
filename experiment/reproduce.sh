#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
export OPENBLAS_NUM_THREADS=1
python3 experiment/prepare.py "${1:-../training-cache}"
python3 experiment/noise.py "${1:-../training-cache}"
bash experiment/run.sh
bash experiment/check.sh
