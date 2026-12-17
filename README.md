# Luma 0.4 for Galaxy Watch 7

Luma is a standalone Wear OS fidget app with touch controls and optional haptics. The app needs no network or motion sensor permissions.

[Try the browser demo](https://timothyson39-wq.github.io/portfolio/projects/luma/demo.html) · [Read the case study](https://timothyson39-wq.github.io/portfolio/projects/luma/)

![Bouncing Ball and Liquid Metal in the browser preview](preview.jpg)

Timothy Son directed the design and tested an early build on a Galaxy Watch 7. Codex assisted with implementation, packaging and automated testing. The updated fluid simulation and haptics still need device testing.

## Try the two new effects

- **Liquid Metal** — Press the pool to part it around your finger. Stir slowly to carry the liquid along. Swipe quickly through the centre and lift to throw a sheet of liquid along the edge. Watch the separated drops collect again.
- **Bouncing Ball** — Drag and flick. The ball stays round as the light inside it shifts with direction and speed. Look for a wave crossing the ball from the point of contact.
- **Ratchet and Spinner** — Trace circles. The spinner ticks as its six markers pass the fixed light at the top.

Hold empty space still for two seconds for the menu. Touching the ball or liquid, or moving your finger, cancels that timer. Tap a mode to resume, tap the theme to alternate A Neon and C Glass, or switch haptics on or off. Use the physical Back or Home button to leave. Your watch remembers the last selected mode, theme and haptic setting.

## How it works

Motion.java runs at a fixed 120 simulation steps per second of simulated time. Liquid uses 112 particles, short-range pressure, cohesion, viscosity and a curved wall. A weak return force helps outlying drops merge when you let go. The particle count is fixed. The number and shape of visible drops depend on the motion. Surface.java combines two spatial scales to reconstruct the surface and reflect a studio light field. This is a stylized two-dimensional model. The ball uses a circular mask with moving ribbons, highlights and a travelling contact wave. The trail follows position history.

The standalone browser file Luma.html includes JavaScript generated from the same simulation and shading methods. Floating-point precision, touch sampling and pixel resolution can vary between devices. Browser controls replace watch haptics. The watch can lower shading resolution during sustained slow rendering without changing the physics. Battery cost, actual frame rate and haptic feel still require watch testing.

## Development

On Linux or macOS, install JDK 17 or newer, zip, Android SDK Platform 35 and Build Tools 35.0.0. Set ANDROID_HOME. Generate a local key once, keep it private and reuse it for subsequent builds.

```sh
export STOREPASS=android
keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias debug -keyalg RSA -validity 9000 -dname "CN=Luma Local Test"
bash build.sh
```

Your locally signed APK will have a different certificate. A switch to your own signing key requires uninstalling any existing differently signed build, which clears preferences.

After building, enable ADB and wireless debugging on the watch. Use Android Platform Tools to pair with the temporary pairing port, then connect with the port shown on the main Wireless debugging screen. Install only on your intended watch.

```
adb pair WATCH_IP:PAIR_PORT
adb connect WATCH_IP:DEBUG_PORT
adb -s WATCH_IP:DEBUG_PORT install -r Luma.apk
adb disconnect WATCH_IP:DEBUG_PORT
```

Turn off debugging after installation. Keep the signing key private.

The supplied PNGs are ready to build. To regenerate the dial, spinner and rim, use Node with Playwright and Chromium and run `node render.cjs` from this directory. Adjust the Chromium path for your machine. To regenerate Luma.html from the Java numeric code and web files, run `python3 web/make_preview.py`. That script handles only the small subset used by Motion and Surface. Check its output if adding new Java syntax.

```sh
mkdir -p checks
javac -d checks java/Motion.java java/Surface.java tests/Checks.java
java -cp checks studio.luma.fidget.Checks
node tests/browser.cjs
```

The Java checks simulate strokes at several speeds and update rates, check reassembly, stress particle containment and check the ball silhouette. The browser test requires Playwright and Chromium. Set CHROMIUM to your executable path if needed.
