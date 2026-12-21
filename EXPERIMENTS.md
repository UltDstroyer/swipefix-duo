# Context model experiments

This returns to 7,812 words × 512 weights. The bidirectional model adds a direct path from the nearest word in each direction to the scorer. It adds 0.5 times that word embedding to the existing state without recirculating the extra signal. State decay stays at 0.375 with gradients propagated three steps. This emphasizes immediate context and does not extend memory.

The decay variants multiply all latent weights by 0.96 between each of five training passes. Latent weights still clip at ±0.36. In the final two quantization-aware passes, magnitudes under the pruning threshold produce zero but can recover through updates. The final mask freezes these zeros. The four remaining values are ±0.09 and ±0.27, scored as ±1 and ±3. A bit per position records presence. Each row stores only the surviving two-bit codes, padded to a byte. Sparse addition and dot products iterate set bits. The build tests all 31,248 blocks against scalar decoding.

| Cumulative change | Original restored / 3500 | Noisy restored / 2184 | Clean edits / 5684 | Latent RMS |
|---|---:|---:|---:|---:|
| Original 4M | 1606 | 114 | 21 | .09669 |
| Direct path | 1766 | 155 | 22 | .09670 |
| Add 4% decay | 1697 | 142 | 19 | .08547 |
| Add pruning below .045 | 1648 | 133 | 19 | .08596 |
| Prune below .065 instead, shipped | 1655 | 148 | 20 | .08649 |

The stronger pruning run has 2,434,702 zeros and 1,565,042 live connections. The mask takes 499,968 bytes. Codes with row padding take 394,234 bytes. Vocabulary, links and skip metadata bring the asset to 1,059,727 bytes versus 1,165,493 in 0.4. The Android package is larger than 0.4 after compression. At runtime the layer adds 124,992 bytes of start indices, so its weight arrays alone slightly exceed the old dense packed array. This is not a measured RAM or speed improvement on Android.

The original simulation uses a closest QWERTY neighbor. The harder simulation perturbs drift, speed and position and decodes over 15,625 words. Just 733 of 2,184 harder errors are recoverable through the 4M candidate graph. These are normalized Taskmaster dialogues with one synthetic substitution each. Each variant uses the same threshold selection rule allowing up to 14 changes among 5,836 validation messages. The shipped cutoff is 791. Results are single-seed comparisons on reused test sets, not fresh estimates for real Gboard messages. In addition to the clean edits the shipped model made 76 non-restoring edits on corrupted inputs. See results.txt and metrics.txt for all counts and desktop timing. Earlier extra protections for dates and numbers are absent in this 4M experiment. Check names, dates and amounts.

## Reproduce

Build the APK offline using the [build instructions](README.md#build-on-linux). For training set ECJ as described in the README and run bash experiment/reproduce.sh in a disposable copy on Linux with Python 3.12, NumPy 2.3.5 and g++. The script downloads source data, generates both evaluations and trains five variants. Training logs and models appear in runs. The script leaves the packaged weights unchanged. Training can vary across machines and dataset revisions. To deploy a retrained variant, copy its binary to assets/r.bin and adjust Sequence.threshold using the corresponding validation cutoff before rebuilding. Evaluation binaries for the dense controls use all-one masks for format compatibility. The dense size comparison uses the original 0.4 format.

## Training data credit

[Taskmaster-1](https://github.com/google-research-datasets/Taskmaster/tree/master/TM-1-2019) by Bill Byrne, Karthik Krishnamoorthi, Chinnadhurai Sankar, Arvind Neelakantan, Amit Dubey, Kyu-Young Kim and Andy Cedilnik, Google LLC, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). We normalized, split and simulated word substitutions for training and evaluation. Project Gutenberg text identifiers and URLs are in experiment/prepare.py. Raw corpora are excluded.
