# PadBridge

Offline companion system for **Android 14 Smart TVs (1 GB RAM)**, **Android Phones**, and **Linux Mint / Kali Linux** laptops:

1. **PadBridge Android App** (single dual-mode APK for TV & Phone):
   - **TV Host Mode**: USB HID/DirectInput KeyMapper, live Controller Tester, offline UDP receiver (mDNS + QR/PIN), hardened low-RAM `AccessibilityService` with rolling diagnostics, ADB/Shizuku-free fallback mode, and direct Settings Intent launchers.
   - **Stream Mode (Moonlight + Sunshine)**: Saves your laptop LAN IP, launches **Moonlight** (`com.limelight`), includes a built-in lightweight RTSP/H.264 fallback viewer, and generates the 1 GB RAM TV low-latency preset (`720p`, `60fps`, `10–15 Mbps`, `H.264`).
   - **Phone Controller Mode**: Auto-discovers TV Host on Wi-Fi (mDNS), pairs with QR URI or 4-digit PIN, and provides a landscape multi-touch gamepad (D-Pad / Analog, ABXY, L1/R1, Select/Start, haptics).
2. **PadBridge Linux Host (`linux-host/`)**:
   - Lightweight **CustomTkinter** desktop app for Linux Mint / Kali Linux (XFCE/GNOME).
   - **Sunshine Control Panel**: Detects native or Flatpak Sunshine, starts/stops server, shows local LAN IP, opens `https://localhost:47990`, and copies the TV streaming preset.
   - **Gamepad Bridge**: Detects USB pads (`/dev/input/js*` & `evdev`), live button/axis tester, starts/stops `xboxdrv` XInput emulation, and provides `SDL_GAMECONTROLLERCONFIG` presets for UCOM / Twin USB & Logitech F310 (D-Input).
   - **Quick Game Launcher**: Adds local games/emulators (RetroArch, Dolphin, PPSSPP, PCSX2, Steam) directly to `~/.config/sunshine/apps.json`.

---

## 1. Download & Install APK on Android TV and Phone

1. Open this repository on GitHub → **Actions** tab.
2. Open the latest **Build PadBridge APK** workflow run and download **`PadBridge-APK`**.
3. Extract the zip to get **`PadBridge-debug-signed.apk`** (zipaligned and signed with v1 + v2 + v3 for Android 14).
4. **Android TV**: Copy via USB flash drive or **Send Files to TV**, allow *Install unknown apps*, and install.
5. **Android Phone**: Install the same APK and choose **Phone Controller** mode.

### Stripped Android 14 TV (1 GB RAM) Accessibility Tips

If your TV launcher hides the standard Apps / Restricted Settings / Accessibility menus:
- Open PadBridge **Setup** tab:
  - Tap **App Info / Restricted** → `⋮` → *Allow restricted settings* (if shown).
  - Tap **Accessibility Settings** → enable **PadBridge Input Bridge**.
- Check **Service Diagnostics (`padbridge_service.log`)** right inside the Setup tab if the service turns off automatically.
- **No Root / Locked ROM Alternative**: Keep **ADB / Shizuku-Free Fallback Mode** ON and switch to the **Stream** tab to play games via **Moonlight + Sunshine** with your controller plugged directly into the Linux laptop.

---

## 2. Run or Install PadBridge Linux Host

### Option A — Download prebuilt binary / `.deb` from GitHub Actions
1. Open **Actions** → **Build PadBridge Linux Host** → download **`PadBridge-Linux-Host`**.
2. Install the `.deb` on Linux Mint / Kali Linux / Ubuntu 24.04 (baseline `x86-64`, no AVX2 required):
   ```bash
   sudo dpkg -i padbridge-host_1.0.1_amd64.deb
   ```
   *(Or run the standalone binary directly: `chmod +x padbridge-host && ./padbridge-host`)*

### Option B — Run from Python source
```bash
sudo apt install python3-tk xboxdrv
cd linux-host
python3 -m pip install -r requirements.txt
python3 app.py
```

If `/dev/input/js0` reports *Permission denied*, grant your user access to input devices and re-login:
```bash
sudo usermod -aG input $USER
```

---

## 3. Pair Moonlight (TV) with Sunshine (Linux Laptop)

1. Install **Sunshine** on your Linux laptop (`.deb` from [LizardByte/Sunshine releases](https://github.com/LizardByte/Sunshine/releases) or Flatpak).
2. Open **PadBridge Linux Host** → **Sunshine Host** tab → click **Start Sunshine** and note your **LAN IP** (e.g., `192.168.1.50`).
3. Click **Open Pairing UI (`https://localhost:47990`)** to complete initial Sunshine setup.
4. Plug your **UCOM / Logitech F310** gamepad directly into the Linux laptop (use the **Gamepad Bridge** tab to test inputs or start `xboxdrv`).
5. On your Android TV, install **Moonlight** (`com.limelight`), open PadBridge **Stream** tab, enter the laptop LAN IP, tap **Launch Moonlight**, and enter the 4-digit PIN inside Sunshine's Web UI.

### Recommended 1 GB RAM TV Streaming Preset
- **Resolution:** `1280x720` (`720p`)
- **Frame Rate:** `60 fps`
- **Bitrate:** `10–15 Mbps` (`12000 kbps`)
- **Video Codec:** `H.264` (hardware decoding)
- **Frame Pacing:** Lowest latency
- **Audio:** Stereo
