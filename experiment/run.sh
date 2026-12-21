#!/usr/bin/env bash
set -eu
mkdir -p runs
g++ -std=c++17 -O3 -march=native -ffast-math experiment/fit.cpp -o fit
train_variant(){ ./fit "$2" "$3" "$4" "runs/$1.bin" 2>"runs/$1.log"; }
train_variant baseline 0 0 0 &
train_variant skip 0.5 0 0 &
train_variant decay 0.5 0.04 0 &
train_variant sparse 0.5 0.04 0.045 &
train_variant strong 0.5 0.04 0.065 &
wait
tail -n 1 runs/*.log
