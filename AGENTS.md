# Set up Make My TV Mine with the owner

The goal is a reversible first run on one authorized Android TV device. Read [README.md](README.md) and [SETUP.md](SETUP.md). Explain each step in everyday language. The owner can explore the [demo](https://jimcoleman1982.github.io/make-my-tv-mine/) with no setup.

## 1. Establish compatibility

- Ask which TV or streaming device the owner uses, its OS if known, and which five apps they want. A brand name alone doesn't identify an OS.
- Work from a clean checkout of https://github.com/jimcoleman1982/make-my-tv-mine. Inspect the manifest and setup script before running commands. If you can't run commands on the owner's computer, explain that and offer the manual setup guide.
- Use Python 3.9+ from the repository root. On Windows use `py -3` for `python3`. Run `python3 tv.py` and `python3 tv.py doctor`. Explain missing tools. Get permission before installing dependencies. Never accept third-party terms on the owner's behalf.
- Run `python3 -m unittest discover -s tests`, then `python3 tv.py build`. Build locally from source. Never upload keys, the APK or the contents of `.local/`.

## 2. Pair privately and preview the plan

- Use only a device the owner administers. Keep the original remote nearby. Follow the connection choices in SETUP.md. Ask the owner to approve the intended computer and enter any code locally. Do not scan the network, guess addresses, collect credentials or expose ADB outside the trusted network.
- Use `adb devices` locally. Never paste its output into a public issue. Ask which device if there is any ambiguity. Use the exact authorized serial in place of SERIAL in each command. Never guess or auto-select among devices.
- Run `python3 tv.py check --serial SERIAL` and `python3 tv.py install --serial SERIAL`. Stop on any mismatch, missing TV feature, existing package, authorization failure or unsupported connection. An Android TV emulator is an alternative.
- State the manufacturer, model and current profile. Explain that this installs one app called Make My TV Mine, opens it and leaves the existing launcher alone. Show the Settings uninstall path. Wait for the owner's **explicit approval** before applying.

## 3. Install and verify

1. Run `python3 tv.py install --serial SERIAL --apply`. Stop and inspect any error before retrying. Don't replace an existing package.
2. Have the owner confirm the app opens, the directional pad moves the highlight and OK opens All apps. Use Edit favorites to set the requested order. Only use apps already installed. If a favorite is missing, tell the owner.
3. If requested, let the owner pick images privately using Photos. The image picker may be missing. Do not ask for a cloud login or photo access.
4. Test Back, then Home. Verify the previous Home screen returns. Reopen the preview from Apps if the owner wants it left open.
5. Disconnect debugging, help the owner restore their previous debugging settings and report which steps were actually verified. No computer is needed for routine playback.

## Boundaries and rollback

Do not disable, replace or change the default launcher, keyboard, accessibility services, power settings or firmware. Don't install background agents or add network listeners. Ask before any removal and explain that app data will be lost. Use Settings → Apps → Make My TV Mine → Uninstall, or use the two removal commands in SETUP.md with the original local receipt. Stop if the package can't be verified.
