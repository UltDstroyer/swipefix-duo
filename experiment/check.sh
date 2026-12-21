#!/usr/bin/env bash
set -eu
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
java -jar "$ECJ" -8 -proc:none -encoding UTF-8 -d "$T" src/{Rules,Context,Weights,Net,Sequence}.java tests/*.java
for variant in baseline skip decay sparse strong;do
 echo "$variant"
 java -cp "$T" dev.lena.swipefix.Matched runs/$variant.bin
done
