# Check Anoki viewing information with your TV remote

**You only need the remote.** Use the TV's own Settings menu, even if you usually watch through a streaming stick or game console. No app, computer, debugging or factory reset required.

## 1. Find the switch

Press **Home**, open **Settings** and follow the row that matches your TV.

| TV interface | Where to go from Settings |
| --- | --- |
| Google TV | **Privacy → Anoki Viewing Information Service** |
| Android TV | **Device Preferences → About → Legal information → Anoki Viewing Information Service** |

[Anoki's privacy policy](https://anoki.ai/privacy-terms/en/privacy-policy) lists both paths under “How do you opt out of ACR?” Automatic content recognition (ACR) can identify what appears on your TV when enabled.

## 2. Read the current setting before pressing OK

- **Disabled**, **Off** or a message saying you haven't opted in? Leave it alone. Press **Back**.
- **Enabled** or **On** and you want to opt out? Choose the option to turn the service off. Read any confirmation before accepting. Go back, reopen the same page and check that it now says **Disabled** or **Off**.
- **Missing or unclear?** Treat it as unknown. Check the manufacturer's instructions for your model. Other services may have different names or controls.

On one Philips Android 11 TV, the Anoki controller was installed and running while this panel showed **Disabled** and said the owner hadn't opted in. A running process alone tells you nothing about consent or whether viewing data was sent.

## 3. Review the other controls separately

| Control | Google TV | Android TV |
| --- | --- | --- |
| Advertising ID | [Settings → Privacy → Ads](https://support.google.com/googletv/answer/13392198?hl=en) | [Settings → Device Preferences → About → Legal information → Ads](https://support.google.com/androidtv/answer/10012572?hl=en) |
| Usage & Diagnostics | [Settings → Privacy → Usage & Diagnostics](https://tv-sound-monitors.philips.com/s/article/What-to-do-when-an-app-or-the-Google-Play-Store-has-stopped-working-on-a-Philips-Google-TV-1700043269995?language=en_US) | [Settings → Device Preferences → Usage & Diagnostics](https://helpguide.sony.net/tv/gusltnr1/v1/en-003/07-01_12.html) |

- **Ads.** If offered, choose **Delete advertising ID** to stop apps using that ID for personalization. **Reset** gives you a new ID. You may still see personalized ads.
- **Usage & Diagnostics.** Turn off automatic reporting if you prefer to skip sharing optional usage and crash reports with Google. Menu locations vary by model.
- **Anoki Live TV X or Stream TV X.** If you use either app, look in the app's **Settings → Ads** for its own personalization choice. [Anoki treats this separately](https://anoki.ai/privacy-terms/en/privacy-policy) from the TV's ACR opt-out.

These steps don't verify network activity or erase previously collected data.

## Optional local helper

Already have an authorized Android Debug Bridge (ADB) connection to a TV you administer? The helper can look for one known Anoki package or request a Settings page. Skip this section if you'd need to enable debugging just for this check.

Use Python 3.9+ from the repository folder with `tv.py` alongside `privacy.py`. On Windows use `py -3` in place of `python3`. Running `python3 privacy.py` alone prints the remote guide without using ADB.

1. With the TV on, run `adb devices` locally. Replace `SERIAL` below with the exact first column for the intended TV marked `device`. Stop if unsure. Keep identifiers and terminal output private.
2. To check for `tv.anoki.acr.controller` in the current Android profile, run the following command. **Either result leaves consent and activity unknown.** The helper doesn't read your screen.

   ```sh
   python3 privacy.py check --serial SERIAL
   ```

3. To preview opening **About** on Android TV, use the first command below. For **Privacy** on Google TV, use the second. Check the displayed manufacturer, model and profile.

   ```sh
   python3 privacy.py open about --serial SERIAL
   python3 privacy.py open privacy --serial SERIAL
   ```

4. Only with the owner's approval, repeat the chosen command with `--apply` at the end. This requests a page in the system TV Settings app (`com.android.tv.settings`). No buttons are pressed and no settings are changed. Some TVs lack that shortcut. Check the screen and use the remote instructions above.
5. Press **Back** or **Home** when done. End the debugging session and restore your previous debugging preferences.

The helper uses the existing TV identity checks in [tv.py](tv.py). It sends commands only to the selected device and saves no report. Its automated tests simulate ADB. Run them locally with `python3 -m unittest discover -s tests`.
