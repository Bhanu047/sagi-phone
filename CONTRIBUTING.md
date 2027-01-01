# Contributing to Sagi Phone

Thanks for wanting to improve Sagi Phone.

## Project structure

| Path | What it is |
|---|---|
| `android/app/src/main/assets/` | UI pages: `panel.js` (deck), `live.js` (looks), `hands.js` (Bluetooth) |
| `android/app/src/main/java/` | Android side: Bluetooth, microphone, reminders |
| `android/app/src/main/cpp/` | Bridge to the on-device AI engine |
| `tests/` | Builds the APK and runs checks against Sagi AI on a computer |
| `docs/` | Screenshots and the full Android guide |

## Building and testing

Every push to `main` builds the APK on GitHub Actions and runs the test suite. When the tests pass, the new APK is published to the Releases page. A version with "quick" in its commit message skips the phone test, so it is not published.

Local testing details are in `tests/` and `docs/android.md`.

- **Socket unit tests:** `tests/android.sh unit` runs on the computer. They cover the plain-HTTP socket that talks to Sagi on the computer: private-address rules, header checks and chunked replies. GitHub runs them before the release build on every push.
- **Signing key:** a release build needs the owner's key. Set `SAGI_KEY_FILE` and `SAGI_KEY_PASS`. Without them `assembleRelease` stops; it never uses the debug key. A debug build needs no key.

## How to help

1. **Bugs** — Open an issue with Android version, phone model if relevant, and what went wrong (Bluetooth pairing, look rendering, key behavior, etc.).
2. **Features** — Open an issue first so we can discuss the idea before large changes.
3. **Pull requests** — Keep them focused. One clear improvement is preferred.

## Notes

- This is still a test version. Stability and clear error handling matter more than new features right now.
- The on-device AI (Qwen) is optional — the deck and Bluetooth keys must keep working without it.
- Safety: anything that could affect the paired computer should be obvious and reversible where possible.

Questions? Open an issue.
