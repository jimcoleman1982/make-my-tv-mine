#!/usr/bin/env python3
"""Review Anoki viewing information with your remote. Run without arguments for the guide."""
import argparse
import re
import sys

from tv import Problem, TV

ANOKI = "tv.anoki.acr.controller"
SETTINGS = "com.android.tv.settings"
ACTIONS = {
    "about": "android.settings.DEVICE_INFO_SETTINGS",
    "privacy": "android.settings.PRIVACY_SETTINGS",
}
GUIDE = """Check with your TV remote. No software or debugging required.

Google TV
  Settings > Privacy > Anoki Viewing Information Service
Android TV
  Settings > Device Preferences > About > Legal information
  > Anoki Viewing Information Service

If Disabled or not opted in, leave it alone. If Enabled and you want
to opt out, turn it off, follow the prompts and reopen it to verify.
Missing or unclear? Treat it as unknown. Check your TV maker's guide.

Separately, review Ads and Usage & Diagnostics. Look under Privacy on
Google TV. On Android TV, try Legal information for Ads and Device
Preferences for Usage & Diagnostics. See PRIVACY.md for details."""
FALLBACK = "Use your remote instead. Run python3 privacy.py for the menu paths."


class ReviewTV(TV):
    def call(self, *args):
        # ADB failures can contain private identifiers or raw device output.
        try:
            return super().call(*args)
        except (Problem, OSError):
            raise Problem("ADB request failed. " + FALLBACK) from None

    def has_package(self, package, *, system=False):
        flags = ("-s",) if system else ()
        lines = self.call("shell", "pm", "list", "packages", *flags,
                          "--user", self.user, package).splitlines()
        if any(not re.fullmatch(r"package:[A-Za-z0-9_.]+", line) for line in lines):
            raise Problem("Unexpected package response. " + FALLBACK)
        # Android's package filter also returns partial matches.
        return "package:" + package in lines

    def review(self):
        found = self.has_package(ANOKI)
        print("Anoki controller package", "found." if found else "not found for this profile.")
        print("Consent and actual use are unknown. Package presence cannot establish either.")
        print(GUIDE)

    def open_settings(self, page, apply):
        if not self.has_package(SETTINGS, system=True):
            raise Problem("Standard system TV Settings package unavailable. " + FALLBACK)
        print(f"Plan to open {page.title()} in TV Settings. You control every choice.")
        if not apply:
            print("Dry run. Confirm the TV and profile before adding --apply.")
            return
        if self.call("shell", "am", "get-current-user") != self.user:
            raise Problem("The active TV profile changed. " + FALLBACK)
        result = self.call("shell", "am", "start", "-W", "--user", self.user,
                           "-a", ACTIONS[page], "-p", SETTINGS)
        if "Status: ok" not in result.splitlines():
            raise Problem("Settings launch unconfirmed. " + FALLBACK)
        print("Launch request accepted. Check the TV screen and continue with your remote.")
        print(GUIDE)


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    subs = parser.add_subparsers(dest="command")
    check = subs.add_parser("check", help="Look for the Anoki package only", allow_abbrev=False)
    launch = subs.add_parser("open", help="Preview opening TV Settings", allow_abbrev=False)
    for command in (check, launch):
        command.add_argument("--serial", required=True, action="append",
                             help="One exact serial already authorized in adb devices")
    launch.add_argument("page", choices=ACTIONS)
    launch.add_argument("--apply", action="store_true", help="Open the approved settings page")
    args = parser.parse_args(argv)
    if args.command is None:
        print(GUIDE)
        return
    if len(args.serial) != 1:
        parser.error("Specify --serial exactly once.")
    device = ReviewTV(args.serial[0])
    device.check()
    if args.command == "check":
        device.review()
    else:
        device.open_settings(args.page, args.apply)


if __name__ == "__main__":
    try:
        main()
    except Problem as exc:
        sys.exit(f"Stopped. {exc}")
