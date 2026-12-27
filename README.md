# VUMusicBar

A lightweight, transparent, and resizable **20-band Live Audio Spectrum Widget** for Android (tested on Android 14, 15, and 16).

Built as a reliable, crash-free alternative to classic VU widgets, **VUMusicBar** visualizes your device's audio output (such as VLC, Spotify, or local media players) directly on your homescreen with a smooth **green–blue–red** vertical gradient, subtle frame, and baseline.

## ✨ Features
- **20-Band Acoustic Spectrum:** Logarithmic frequency distribution from deep bass (left) to high treble (right).
- **Dynamic Range & Noise Gate:** Automatically filters out background chip noise and pauses cleanly between tracks, while keeping soft passages (*pianissimo*) in green/blue and pushing loud beats into red.
- **Transparent & Resizable Widget:** Scales smoothly both horizontally and vertically on your homescreen so you can align it right underneath your favorite music player widget (like VLC or KWGT).
- **Stable Foreground Service:** Runs reliably on modern Android versions (14–16) without being killed by aggressive battery management.

## 📲 Installation & Usage
1. Download the latest `VUMusicBar-v1.0.apk` from the **[Releases](../../releases)** section and install it on your Android device.
2. Open **VUMusicBar** and tap **"1. Rechten geven & Service starten"** to grant audio visualization (`RECORD_AUDIO`) and notification permissions.
    - *Note for Android 14–16:* If Android restricts permissions for sideloaded APKs, go to **Settings > Apps > VUMusicBar > ⋮ (top right) > Allow restricted settings**.
3. Go to your homescreen, long-press an empty space, and select **Widgets**.
4. Find **VUMusicBar** and drag it onto your homescreen.
5. Long-press the widget to resize its width and height to fit your layout.
6. Play music in VLC or any other media app and enjoy!

## 🛠️ Built With
- **Language:** Kotlin (Android XML Views & Custom `Canvas` rendering)
- **Audio Engine:** Android `Visualizer` API (FFT & Waveform)
- **Compatibility:** Android 8.0+ (optimized for Android 14, 15, and 16)

## 📄 License
This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
