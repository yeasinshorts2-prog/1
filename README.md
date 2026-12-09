# PC–Phone Remote Control (Android + Windows)

A same-Wi-Fi Android screen-mirroring and input-control starter project.

## What works in this MVP
- Android captures its display using the official `MediaProjection` consent flow.
- JPEG frames stream over WebSocket to the Windows PC.
- The Windows viewer displays the phone screen.
- PC mouse clicks / drags are sent as normalized touch gestures.
- PC keyboard text is sent to the Android Accessibility service.
- Back, Home and Recents buttons are available.
- GitHub Actions builds a debug APK and a Windows EXE artifact.

## Important Android limitation
Android does **not** allow an ordinary app to silently inject arbitrary system-wide touch events. This project uses an explicitly enabled `AccessibilityService` and `dispatchGesture`. The user must enable it in Android Settings. Some secure screens, banking apps, DRM video and protected system surfaces cannot be captured or controlled. Keyboard text injection is best-effort and depends on the focused app exposing an editable accessibility node.

## Requirements
- Windows 10/11 PC
- Android 8.0+ (API 26+; Android 10+ recommended)
- Both devices on the same Wi-Fi/LAN
- Android Studio (for local Android builds)
- Python 3.11+ (for local PC server)

## Run on Windows
1. Install Python 3.11+.
2. Open PowerShell in `pc-server`.
3. Run:
   ```powershell
   py -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   py server.py
   ```
4. The app shows the PC's LAN IP and pairing token. Keep the firewall prompt enabled for **Private networks only**.

## Build/install Android app
- Open `android-app` in Android Studio and let Gradle sync.
- Build > Build Bundle(s) / APK(s) > Build APK(s).
- Install the generated debug APK on your Android phone.

## Connect
1. Start `PC Phone Remote` on Windows.
2. On Android, open the app and enter the PC IP shown in the Windows window.
3. Enter the pairing token shown on Windows.
4. Tap **Connect & Start Mirroring** and approve Android's screen-capture prompt.
5. Enable **PC Phone Remote Accessibility** when prompted in Android Accessibility settings.
6. Return to the app. Use the PC viewer:
   - Left click = tap
   - Left mouse drag = swipe/drag
   - Type in the PC window = send text
   - Buttons = Back / Home / Recents

## Network and security
- The server binds to `0.0.0.0:8765` for local-network access.
- Pairing token is generated on each server launch.
- This MVP uses unencrypted WebSocket (`ws://`) and is intended only for a trusted private Wi-Fi network. Do not expose port 8765 to the internet or use public Wi-Fi.
- Windows Firewall may require allowing Python on Private networks.
- For production, add TLS, persistent device pairing, reconnect handling, adaptive video encoding and signed release builds.

## GitHub Actions
Push this repository to GitHub. The workflow `.github/workflows/build.yml` builds:
- Android debug APK
- Windows standalone EXE

Artifacts are attached to each workflow run. The workflow also creates a GitHub Release when you push a tag such as `v0.1.0`.

## Project structure
- `android-app/`: Kotlin Android app
- `pc-server/`: Python Windows viewer/server
- `.github/workflows/`: CI builds
