# SwipeFix Duo 0.9 · Spelling and punctuation

SwipeFix Duo adds punctuation to English messages while you keep using Gboard for swipe typing, stickers and GIFs. It works on Android 13 or later. Try it in the practice box before enabling Google Messages or Discord.

| Draft | After a pause |
|---|---|
| Hey can you send me the address | Hey, can you send me the address? |
| If you get home early can you call me | If you get home early, can you call me? |
| can you turn it of | can you turn it off? |

**Status** · Experimental v0.9. The local tests cover text processing and simulated spelling suggestions. Live Google spell checking and cross-app edits still need device testing.

**Privacy** · SwipeFix Duo has no internet permission. Optional spelling sends eligible text to your selected Google spelling provider. Cross-app use requires Accessibility access. Disable the original pre-Duo service before enabling Duo.

[Build and test](#build-on-linux) · [Device checklist](DEVICE_TESTS.md) · [Model experiments](EXPERIMENTS.md)

## Pause and word fixes

The pause defaults to 1.5 seconds. Tap the Pause button to cycle through 1, 1.5, 2 and 3 seconds. Explicit sentence endings still trigger after 110 ms. The optional spelling provider may take up to 250 ms more. In punctuation mode a local rule changes likely sentence-final “of” to “off” in recognized verb phrases, including “can you fuck of” → “can you fuck off?”. This rule can misinterpret fragments. It leaves earlier sentences intact.

## Practice first

1. Open Duo and tap Try sample. After a 1.5-second pause, “Hey can you send me the address” should become “Hey, can you send me the address?” Undo is available in practice. No accessibility permission is needed here.
2. To include spelling, choose Google or Gboard as the Android English spell checker and enable Google spelling first. The selected provider receives the last eligible sentence. Its privacy and network settings apply. Try “Hey can you send me the adress”. Only the final edit is applied.
3. Punctuation mode runs English rules locally after spelling and bypasses the earlier word-replacement models. Turn it off to restore those models. You can turn off final periods separately. Short replies, mixed punctuation and ellipses are usually left alone. Digits, links, emoji and some non-English text can cause a sentence to be skipped.
4. Only the latest sentence is considered. A long mid-sentence pause may trigger an early edit. The rules cannot reliably recover every clause boundary or infer intent. If Gboard is still composing, try pressing space after the last word. Use the Check after a pause switch to opt out of pause-based edits.
5. To use in Google Messages or Discord, enable the app in Duo and enable SwipeFix Duo in Accessibility. Try an unsent draft first. Disable the service to revoke access. Android may restrict sideloaded services.

PunctChecks covers 58 editing and preservation cases and two period preferences, including a simulated spelling suggestion followed by punctuation. Actual Google and cross-app behavior require device testing.

## Integration details

Duo uses TextServicesManager and the currently selected English spelling service. It checks provider package names against the list in SpellPass.java. It cannot force a provider or invoke proprietary Gboard autocorrect or proofreading. No response within 250 ms, an unsupported provider, or an unavailable session falls back to local correction. The practice speed test excludes the provider. Only recommended top suggestions flagged as typos outside the dictionary with a single insert, deletion, replacement or adjacent transposition qualify. Lowercase English words only. The spelling request skips sentences with digits and common link, mention and code markers. Changing drafts invalidates pending requests. Selection and commit remain separate Android operations.

The 23 tests in DuoChecks use simulated suggestions and the bundled model. Live provider, Android timing and cross-app editing require device validation. The research benchmarks in EXPERIMENTS.md cover the inherited 0.6 context model only.

## Behavior and limits

- Checks the final sentence after 110 ms of inactivity following . ! or ? and optionally after 1.5 seconds without punctuation. Active composition, new input, moving the cursor or switching editors may skip a correction. Rapidly starting another sentence can skip the last one. Never sends a message.
- The Android accessibility input method can access editor data. The code requests surrounding text only in the enabled packages and ordinary text or message field types. This can include non-chat fields. No window content retrieval. Skips password types, no-suggestion fields and editors requesting no personalized learning. Do not use for sensitive drafts.
- Cross-app changes require a collapsed cursor at the end and a draft of at most 512 UTF-16 units. The service verifies the selected suffix before replacement. Selection and replacement are separate operations. Unsupported editors may leave text selected, miss corrections or race with typing. Formatting may change. Undo is practice-only. Check drafts before sending.
- No sticker import or keyboard replacement. Your keyboard continues to provide its usual media and gestures. Rules can misinterpret valid sentences. See src/Rules.java and tests/Checks.java.
- Device validation pending. Test rapid typing, switching apps, URLs, changing selection, emoji, and disabling the service before everyday use.

## Build on Linux

Install Java 21, curl and zip. Download the Eclipse compiler and run the local tests without an Android SDK.

```bash
export ECJ="$HOME/.cache/swipefix/ecj-3.39.0.jar"
mkdir -p "$(dirname "$ECJ")"
curl -fsSL https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.39.0/ecj-3.39.0.jar -o "$ECJ"
echo "01f5a92ac19bb2b3bf85e295a68f2c73c264369109158b566ce9b490af982948  $ECJ" | sha256sum -c -
./build.sh --test
```

For the APK, set `ANDROID_HOME` to your Android SDK directory. With Android command-line tools on PATH, run these commands from the same shell.

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
./build.sh
adb install -r SwipeFix-0.9.apk
```

The script runs tests, builds the APK and verifies its signature. You can override the SDK paths with `ANDROID_JAR` and `BUILD_TOOLS`. Both model files are included. Training is optional.

**Signing** · A first build creates a local development key at `~/.android/swipefix-test.p12` with a public test password. Keep it out of Git. Use a separate protected key for production. Android requires the same signing certificate to update an existing install. If yours differs, use a separate test device or uninstall the previous build first, which clears its local settings.

## Project layout

- `src/` contains the activity, accessibility service, spelling adapter and local correction logic.
- `res/` and `AndroidManifest.xml` define Android resources and service registration.
- `assets/` holds compact and pruned model weights.
- `tests/` contains Java checks, fixtures and desktop benchmarks.
- `experiment/` contains the optional [model training and evaluation workflow](EXPERIMENTS.md).
