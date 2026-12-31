# Try it on one TV

This is an ordinary app. The physical **Home** button still takes you to the original TV interface. If you want to explore without a TV, use an [Android TV emulator](https://developer.android.com/training/tv/get-started/create).

## 1. Check the computer

Run the commands from the project folder. On Windows, substitute `py -3` for `python3`.

```sh
python3 tv.py
python3 tv.py doctor
```

Use Python 3.9 or newer and JDK 17. In [Android Studio’s SDK Manager](https://developer.android.com/studio/intro/update#sdk-manager), install an Android SDK Platform (API 30 or newer), Android SDK Build-Tools 35.0.0 or newer, and Android SDK Platform-Tools. If you already have [sdkmanager](https://developer.android.com/tools/sdkmanager), you can install these SDK packages.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
```

If tools are missing, set `JAVA_HOME` to the JDK directory and `ANDROID_HOME` to the Android SDK directory. Add the SDK’s `platform-tools` directory to your PATH. Run `doctor` again.

## 2. Build locally

```sh
python3 tv.py build
```

This creates `build/preview.apk` and verifies its signature. Your computer generates a signing key and password for this checkout. Keep `.local/` private and keep the folder until you remove the preview. Never send its contents to a chat or commit them. The build needs no TV, cloud account, or project-specific Python packages.

## 3. Connect with the owner present

Use a TV you own or administer. On most Android TVs, open **Settings → System → About** or **Device Preferences → About**. Select the build number seven times to reveal **Developer options**. Menu labels vary.

- **Wireless debugging** on supported TVs running Android 13 or newer lets the owner pair on a trusted home network. Choose **Pair device with pairing code**. Run `adb pair PAIRING_ADDRESS` and enter the code in the terminal when prompted. Use `adb connect CONNECTION_ADDRESS` if needed. Copy each address with its port from the TV. The pairing and connection ports can differ.
- **Other TVs** may support a manufacturer-documented debugging connection or USB debugging. Follow the manufacturer’s instructions. If the TV lacks a supported connection or blocks sideloading, stop or use an emulator.

Review the [official ADB pairing guide](https://developer.android.com/tools/adb). Only approve the intended computer. Never expose debugging on the internet. Keep pairing codes, addresses and device identifiers private.

```sh
adb devices
python3 tv.py check --serial SERIAL
```

Replace `SERIAL` with the exact first column for one device marked `device`. If it says `offline` or `unauthorized`, reconnect or confirm authorization on the TV. Match the printed manufacturer, model and Android profile with the intended TV. If two TVs look alike, disconnect the other one first.

## 4. Preview, then install

```sh
python3 tv.py install --serial SERIAL
```

Without `--apply`, the command only checks the TV and prints the plan. After the owner confirms the target and approves installation, wake the TV and run the command below.

```sh
python3 tv.py install --serial SERIAL --apply
```

Look for **Make My TV Mine** on screen. Try the directional pad, **OK**, **Back**, and **All apps**. Press **Home** to confirm you can leave. Reopen the preview from Apps. No accessibility, keyboard, account, or default launcher changes are required.

The tool stops if the package already exists. If verification fails after an install, inspect the TV’s Apps list before retrying. Once finished, disconnect the debugging session, turn off debugging and remove the computer from paired debugging devices if you no longer need it. Normal use requires no computer.

## 5. Remove it anytime

The simplest option is **Settings → Apps → Make My TV Mine → Uninstall**. With the same checkout and an authorized connection, you can also remove it from a terminal.

```sh
python3 tv.py remove --serial SERIAL
python3 tv.py remove --serial SERIAL --apply
```

The second command removes the preview and its app data for the current Android profile. It requires an installed APK matching a local receipt. If the receipt is missing, the APK changed, or the TV blocks verification, inspect the app and use TV Settings instead.

## Testing the setup tool

```sh
python3 -m unittest discover -s tests
```

Tests use a simulated ADB connection. They exercise device checks, dry runs, installation and removal without connecting to your TV.
