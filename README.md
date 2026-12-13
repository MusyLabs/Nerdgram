<div align="center">

<!-- Logo placeholder: add docs/assets/logo.png and reference it here -->
<!-- <img src="docs/assets/logo.png" alt="Nerdgram logo" width="128"> -->

# Nerdgram

**A fast, privacy-conscious, third-party Telegram client for Android — built on Nagram / Nekogram.**

[![License: GPL-3.0](https://img.shields.io/badge/License-GPL--3.0-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android-green.svg)](#download)
[![Based on](https://img.shields.io/badge/Based%20on-Nagram%20%2F%20Nekogram-orange.svg)](#credits)

</div>

---

## About

Nerdgram is an independent, open-source Telegram client for Android. It is a
fork of [Nagram](https://github.com/NextAlone/Nagram), which itself builds on
NekoX and [Nekogram](https://gitlab.com/Nekogram/Nekogram), and ultimately on
the official [Telegram for Android](https://github.com/DrKLO/Telegram) source
code.

The goal of Nerdgram is a clean, power-user-friendly client: the rich feature
set of the Nekogram family, a distinct monochrome identity, better typography
for Persian/Arabic-script text, and a handful of practical quality-of-life
improvements — without ads, analytics, or tracking added on top.

> **Disclaimer:** Nerdgram is an unofficial, third-party client. It is not
> affiliated with, endorsed by, or connected to Telegram Messenger Inc. in any
> way. "Telegram" is a trademark of its respective owner.

## Screenshots

<!-- Screenshots placeholder: add images under docs/screenshots/ and embed them here -->
<!-- | Chat list | Chat | Settings | -->
<!-- |---|---|---| -->
<!-- | ![Chat list](docs/screenshots/chat-list.png) | ![Chat](docs/screenshots/chat.png) | ![Settings](docs/screenshots/settings.png) | -->

Screenshots coming soon.

## Features

### Nerdgram additions

- **Restricted-media resend** — AyuGram-style handling that lets you save and
  re-send media from chats where forwarding/saving is restricted, fetching a
  fresh copy of the media before re-sending so photos and videos save
  correctly.
- **Vazirmatn typography** — bundled Vazirmatn font for clean, readable
  Persian/Arabic-script text throughout the UI.
- **Screenshot control** — an option to disable `FLAG_SECURE`, with screenshot
  notifications suppressed, so you decide what happens on your own device.
- **No sponsored messages by default** — sponsored/ad messages in channels are
  hidden out of the box.
- **Local Premium visibility fixes** — Premium-related UI elements render
  correctly on the client side.
- **Account-age display** — see how old an account is at a glance.
- **Distinct branding** — monochrome launcher icon and Nerdgram wordmarks,
  clearly separate from upstream branding (see [BRANDING.md](BRANDING.md)).
- **Power-user defaults** — sensible advanced options enabled by default, so
  the client is useful immediately after install.

### Inherited from Nagram / NekoX / Nekogram

Nerdgram keeps the extensive feature set of its upstreams, including:

- **Unlimited accounts** — sign in with as many Telegram accounts as you need.
- **Advanced proxy support** — MTProxy (including IPv6), Shadowsocks, VMess,
  Trojan and more, with subscription import, speed tests, sorting and
  automatic switching.
- **Message tools** — combine messages, forced copy, invert reply, quick
  reply from the long-press menu, undo/redo, and editable text styles.
- **Stickers & emoji** — custom emoji packs, adding stickers without a pack,
  and sticker-set backup/restore/share.
- **Translation** — built-in message and Instant View translation, including
  Google Cloud Translate / Yandex.Translate providers, plus OpenCC Chinese
  conversion.
- **Extra options** — custom cache directory, link-preview controls,
  notification options without Google Services, QR-code login, and much more.
- **Material themes** and Telegram X–style icons and menus.

For the full upstream feature list, see the
[Nagram repository](https://github.com/NextAlone/Nagram) and the archived
[NekoX README](README.NekoX.md) included in this repository.

## Download

Pre-built APKs are published on the
[GitHub Releases](https://github.com/MusyLabs/Nerdgram/releases) page of this
repository. Download the APK for your device architecture (most modern phones
use `arm64-v8a`), then install it — you may need to allow installation from
your browser or file manager in Android settings.

If no release is available yet, you can build Nerdgram from source using the
instructions below.

## Build from source

> **Note for Windows users:** please use a Linux VM (such as WSL2) or dual-boot.
> The native build toolchain expects a Unix-like environment.

### Requirements

- A Debian/Arch-based Linux distribution, or macOS
- Native tools: `gcc`, `go`, `make`, `cmake`, `ninja`, `yasm`

  ```shell
  # Debian-based
  sudo apt install gcc golang make cmake ninja-build yasm

  # Arch-based
  sudo pacman -S base-devel go ninja cmake yasm

  # macOS
  xcode-select --install
  brew install go cmake ninja yasm
  ```

- JDK 17
- Android SDK with `platforms;android-36`, `build-tools;36.0.0`,
  `ndk;27.2.12479018`, and CMake — installable via
  [Android Studio](https://developer.android.com/studio) or `sdkmanager`:

  ```shell
  sdkmanager --sdk_root $HOME/Android/SDK --install \
    "build-tools;36.0.0" "platforms;android-36" "ndk;27.2.12479018" \
    "cmake;3.18.1" "cmake;3.22.1"
  ```

### Steps

1. Clone the repository and its submodules:

   ```shell
   git clone --recursive https://github.com/MusyLabs/Nerdgram.git
   cd Nerdgram
   # or, in an existing clone:
   git submodule update --init --recursive
   ```

2. Build the native dependencies:

   ```shell
   ./run init libs
   ./run libs native
   ```

3. Create `local.properties` with your own Telegram API credentials
   (from [my.telegram.org](https://my.telegram.org/auth)) and signing details:

   ```properties
   sdk.dir=/path/to/Android/SDK
   TELEGRAM_APP_ID=123456
   TELEGRAM_APP_HASH=your_api_hash
   ```

   Replace `TMessagesProj/release.keystore` with your own keystore and set
   `ALIAS_NAME`, `KEYSTORE_PASS`, and `ALIAS_PASS` accordingly. If you want
   Firebase Cloud Messaging to work, replace `google-services.json` with your
   own.

4. Build with Gradle:

   ```shell
   ./gradlew assembleRelease   # or assembleDebug
   ```

   The resulting APKs are written under `TMessagesProj/build/outputs/apk/`
   (or the corresponding app module's output directory).

Continuous-integration builds are defined in
[`.github/workflows/`](.github/workflows/); signing material is supplied to CI
exclusively through repository secrets and is never committed to the tree.

## Privacy

- **No added analytics or tracking.** Nerdgram does not add any analytics,
  telemetry, or tracking of its own on top of the upstream code.
- **Your data stays yours.** Chats, media, and settings are stored locally on
  your device, exactly as in the upstream client. Nerdgram operates no
  servers that receive your messages.
- **Direct MTProto connection.** Like every Telegram client, Nerdgram talks
  directly to Telegram's servers using the
  [MTProto protocol](https://core.telegram.org/mtproto). Your messages are
  subject to [Telegram's Privacy Policy](https://telegram.org/privacy).
- **Open source.** The complete source code is available under the GPL-3.0, so
  anyone can audit exactly what the app does.

As with any third-party client, only install builds from sources you trust, or
build the app yourself from this repository.

## Credits

Nerdgram stands on the shoulders of:

- [Telegram for Android](https://github.com/DrKLO/Telegram) — the original
  open-source client
- [Nekogram](https://gitlab.com/Nekogram/Nekogram) — the feature-rich fork
  that started this lineage
- [NekoX](https://web.archive.org/web/20240306062834/https://github.com/NekoX-Dev/NekoX)
- [Nagram](https://github.com/NextAlone/Nagram) by
  [@NextAlone](https://github.com/NextAlone) — the direct upstream of
  Nerdgram
- [Pigeongram](https://gitlab.com/JasonKhew96/Nekogram),
  [Nullgram](https://github.com/qwq233/Nullgram),
  [TeleTux](https://github.com/TeleTux/TeleTux), and
  [OwlGram](https://github.com/OwlGramDev/OwlGram) for features and ideas
  incorporated along the way

Branding note: the Nagram name and its application-icon artwork are brand
assets of their respective owners and are **not** used as Nerdgram's identity;
see [BRANDING.md](BRANDING.md) for the full policy. Nerdgram uses its own name
and icon.

## License

Nerdgram is free software, licensed under the
[GNU General Public License v3.0](LICENSE). You may use, study, share, and
modify it under the terms of that license. There is no warranty, to the extent
permitted by law.

---

<div align="center">

Made by <b>MusyLabs</b>

</div>
