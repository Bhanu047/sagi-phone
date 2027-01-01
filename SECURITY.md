# Security

Sagi Phone can type and click on a computer, because it presents itself as a Bluetooth keyboard and mouse. Treat the phone like a keyboard you left on the desk.

The desktop app has the matching page: [Sagi AI security](https://github.com/Bhanu047/sagi-ai/blob/main/SECURITY.md).

## Bluetooth

- Pair the phone only with a computer you control.
- On a company laptop, ask IT first. Many work machines block new keyboards.
- While it is paired, anyone who can unlock the phone can send keystrokes.
- Use the PIN lock on the keys when you step away. You choose which desk signs allow notes from other people.
- To stop it, unpair the phone in the computer's Bluetooth settings and in the phone's Bluetooth settings.
- If the link drops, forget the device on both sides and pair again. Do not leave an old pairing you no longer use.

The keys work with the phone plugged in. An old phone used as a desk companion should stay on power. Bluetooth will drop if the phone sleeps or the battery dies.

## With Sagi AI

Over Wi-Fi, the phone can use your real app list and shared chats from [Sagi AI](https://github.com/Bhanu047/sagi-ai). That link is off on the computer until you turn **Sagi on my phone** on and scan the code.

- The code contains a secret. Do not share a photo of it.
- Use the home code only on Wi-Fi you trust.
- Turn the phone page off on the computer to cut the link.
- Plain HTTP is off in the app. The phone talks to Sagi on your computer in plain HTTP only at private home addresses, through a socket that checks the address, the path, the method and the header names first. Every other connection uses HTTPS.

## On the phone

- "Hey Sagi" is off until you turn it on. Voice match is still experimental.
- The on-device AI (Qwen, about 1.3 GB) is optional. Questions you ask it stay on the phone. The keys work without that download.
- This build is a test APK. It is not on the Play Store. Install it only from [this repository's Releases](https://github.com/Bhanu047/sagi-phone/releases).
- A signed release needs an Android keystore that stays offline. Do not commit that keystore.

## Reporting a problem

Open an issue. Do not paste pairing codes, PINs, or notes other people left on the desk sign.
