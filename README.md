# Sagi Phone

**Turn an old Android phone into a desk companion and control deck.**

Left alone, it shows a living face. Touch it, and it becomes a customizable deck of keys for your apps, meetings, focus time and music.

Works in two ways:
- **Standalone** — Bluetooth keyboard + mouse for any computer (nothing to install on the computer)
- **With [Sagi AI](https://github.com/Bhanu047/sagi-ai)** — full integration over Wi-Fi, shared chats, real app list, and more

![The phone at rest, with Sagi](docs/deck-sagi-rest.webp)

![The phone as a deck of keys](docs/deck-sagi.webp)

## Requirements

- Android 9 or newer
- 64-bit phone
- Optional: ~1.3 GB free for the on-device Qwen AI model (the keys work without it)
- Power: leave the phone plugged in. Bluetooth drops if it sleeps or the battery dies

This is a test version. It is not on the Play Store.

## What it can do

- **Any computer by Bluetooth** — the phone acts as a keyboard, mouse, presentation clicker and gamepad. Nothing to install on the computer. Trackpad with left, right and middle click, double click, drag, scroll, pinch zoom, pointer speed and air mouse; a keyboard with navigation keys, shortcuts and sticky Ctrl, Shift, Alt or Win/Cmd. On a company laptop, ask IT first. Pair only a computer you control, and unpair it when you are done. See [SECURITY.md](SECURITY.md).
- **Your own computer with [Sagi AI](https://github.com/Bhanu047/sagi-ai)** — over your Wi-Fi, with your real list of apps and shared chats. The link is off until you turn it on and scan the code.
- **Home** — the first version of the new Home screen: Sagi in the middle, a live status, quick keys for Talk, Ask, Control PC and Work, the computer link, and your next reminder and latest chat.
- **A sign for your desk** — Free, Busy, In a meeting, On a call, Away, At lunch or Gone for today.
- **While you are away** — colleagues can leave a note, and a PIN can lock the keys. You choose which signs allow notes.
- **Your day** — one thing for today, focus and breaks, to-do, notes, weather, news and your week as a chart.
- **Your own keys** — names, pictures, colors, folders, ready-made templates, and several steps in one key.
- **Tools** — Bluetooth gamepad, presentation remote with volume-key clicker, voice typing, wake-on-LAN with a magic packet, air mouse, phone clipboard typing, and quick keys for copy, paste, app switch, lock, screenshot and desktop. With Sagi on the computer by Wi-Fi, Copy, Paste, Switch and Present ask Sagi to press those keys, and it has computer power keys and a command box for any request instead of screenshot and desktop.
- **16 looks** — Sagi in 3D, Buddy, Face, Flip board, Robot, Cat, Dog, Jelly, Astro, Ghost, Dots, Mercury, Owl, Panda, Planet and Plant.

![Some of the looks](docs/deck-looks.webp)

![The sign At lunch, with a button for a note](docs/deck-sagi-sign.webp)

## Experimental — leave these off

- **"Hey Sagi"** is off until you turn it on. Teaching your voice takes four tries, and it has not been tested with many voices.
- **On-device AI** (Qwen, about 1.3 GB) is a separate download. The keys and the desk sign work without it.

## If the connection drops

Sagi remembers your computer and connects again by itself when Wi-Fi or Bluetooth comes back. On Wi-Fi it finds Sagi on the same network, checks every few seconds and syncs when the computer answers. The state shows **Connected**, **Connecting**, **Reconnecting**, **Offline** or **New code needed**. On Bluetooth it tries again while Sagi is on the screen. The first connection still needs the QR code from Sagi on the computer.

If it still does not connect, open **Computer** or the settings. The screen shows the computer name and address, and says what is wrong. If the code of Sagi on your computer is old, scan the new code. For Bluetooth, forget the phone on the computer, forget the computer on the phone, then pair again. Do not keep an old pairing you no longer use.

## Put it on your phone

1. On the phone, open the [download page](https://github.com/Bhanu047/sagi-phone/releases) and tap **Sagi-Android.apk**.
2. Open the file. Android asks if this source may install apps — allow it for your browser.
3. Tap **Install**.

The [guide](docs/android.md) explains every page and key.

## Security

See [SECURITY.md](SECURITY.md). The short version: the phone is a keyboard, so lock it with the PIN when you walk away.

## For developers

| Folder | What is inside |
|---|---|
| `android/app/src/main/assets/` | The pages of the app: `panel.js` (the deck), `live.js` (the living looks), `hands.js` (the Bluetooth keys) |
| `android/app/src/main/java/` | The Android side: Bluetooth, microphone, reminders |
| `android/app/src/main/cpp/` | The bridge to the AI engine |
| `tests/` | Builds the app and tries it on an Android system, together with Sagi on a computer |

Every change on `main` is built and tested on GitHub. When the test passes, the new file appears on the download page.

See [CONTRIBUTING.md](CONTRIBUTING.md).

## License and other people's work

GPL-3.0, see [LICENSE](LICENSE). Sagi was created by Bhanu Vejendla.

| Work | Used for | License |
|---|---|---|
| [llama.cpp](https://github.com/ggml-org/llama.cpp) | Runs Qwen inside the phone | MIT |
| [ZXing](https://github.com/zxing/zxing) 3.5.3 | Reads the code of your computer | Apache-2.0 |
| Mukta, Marcellus | Fonts | OFL, see the files in `assets/` |

Names of apps such as Teams and Excel belong to their owners. Sagi is not connected with them.
