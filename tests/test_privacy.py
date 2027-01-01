"""Allow only the expected ADB requests to a simulated TV."""
import contextlib
import io
import unittest
from unittest.mock import patch

import privacy
import tv


class PrivacyTests(unittest.TestCase):
    def setUp(self):
        stack = contextlib.ExitStack()
        self.addCleanup(stack.close)
        self.output = stack.enter_context(contextlib.redirect_stdout(io.StringIO()))
        stack.enter_context(contextlib.redirect_stderr(io.StringIO()))
        self.adb = stack.enter_context(patch.object(tv, "adb_tool", return_value="adb"))
        stack.enter_context(patch.object(tv, "run", side_effect=self.transport))
        self.state = ("get-state",)
        self.user = ("shell", "am", "get-current-user")
        packages = ("shell", "pm", "list", "packages")
        self.controller = packages + ("--user", "10", "tv.anoki.acr.controller")
        self.settings = packages + ("-s", "--user", "10", "com.android.tv.settings")
        self.replies = {
            self.state: "device",
            ("shell", "getprop", "ro.build.version.sdk"): "30",
            ("shell", "pm", "list", "features"): "feature:android.hardware.type.television",
            self.user: "10",
            ("shell", "getprop", "ro.product.manufacturer"): "Example",
            ("shell", "getprop", "ro.product.model"): "TV",
        }
        self.preflight = list(self.replies)
        self.log = []

    def transport(self, binary, flag, serial, *args):
        self.assertEqual((binary, flag, serial), ("adb", "-s", "tv-1"))
        self.log.append(args)
        self.assertIn(args, self.replies)
        reply = self.replies[args]
        if isinstance(reply, Exception):
            raise reply
        return reply

    def cli(self, *args):
        self.output.seek(0)
        self.output.truncate()
        self.log.clear()
        privacy.main([*args, "--serial", "tv-1"])
        return self.output.getvalue()

    def test_remote_guide_needs_no_adb(self):
        privacy.main([])
        guide = self.output.getvalue()
        self.assertIn("Settings > Privacy > Anoki Viewing Information Service", guide)
        self.assertIn("Device Preferences > About > Legal information", guide)
        self.assertIn("leave it alone", guide)
        self.adb.assert_not_called()

    def test_unsafe_or_ambiguous_arguments_never_connect(self):
        for args in (["check"], ["open", "privacy"], ["check", "--serial", "x", "--apply"],
                     ["check", "--serial", "x", "--serial", "y"],
                     ["open", "about", "--serial", "x", "--app"],
                     ["open", "anything", "--serial", "x", "--apply"]):
            with self.subTest(args=args), self.assertRaises(SystemExit):
                privacy.main(args)
        with self.assertRaises(tv.Problem):
            privacy.main(["check", "--serial", "two devices"])
        self.adb.assert_not_called()

    def test_reject_unauthorized_non_tv_or_invalid_profile(self):
        for key, reply in [(self.state, "unauthorized"), (self.state, "offline"),
                           (("shell", "pm", "list", "features"), "feature:android.hardware.camera"),
                           (self.user, "unknown")]:
            with self.subTest(reply=reply), patch.dict(self.replies, {key: reply}):
                with self.assertRaises(tv.Problem):
                    self.cli("open", "about", "--apply")
                self.assertEqual(self.log[-1], key)

    def test_check_never_infers_consent(self):
        for suffix, message in [("", "package found"), (".other", "package not found"),
                                (None, "package not found")]:
            self.replies[self.controller] = "" if suffix is None else "package:" + privacy.ANOKI + suffix
            result = self.cli("check")
            self.assertEqual(self.log, self.preflight + [self.controller])
            self.assertIn(message, result)
            self.assertIn("Consent and actual use are unknown", result)

    def test_errors_do_not_expose_device_output(self):
        for reply in ["Error reading private-output", tv.Problem("private-output")]:
            self.replies[self.controller] = reply
            with self.assertRaises(tv.Problem) as error:
                self.cli("check")
            self.assertNotIn("private-output", str(error.exception))
            self.assertNotIn("private-output", self.output.getvalue())

    def test_only_explicit_apply_can_launch_settings(self):
        self.replies[self.settings] = "package:com.android.tv.settings"
        for page, action in [("about", "DEVICE_INFO_SETTINGS"), ("privacy", "PRIVACY_SETTINGS")]:
            self.assertIn("Dry run", self.cli("open", page))
            self.assertEqual(self.log, self.preflight + [self.settings])
            launch = ("shell", "am", "start", "-W", "--user", "10",
                      "-a", "android.settings." + action, "-p", "com.android.tv.settings")
            self.replies[launch] = "Status: ok"
            self.assertIn("accepted", self.cli("open", page, "--apply"))
            self.assertEqual(self.log, self.preflight + [self.settings, self.user, launch])
            self.replies[launch] = "Status: timeout"
            with self.assertRaisesRegex(tv.Problem, "unconfirmed"):
                self.cli("open", page, "--apply")

    def test_missing_system_settings_or_changed_profile_stops_launch(self):
        self.replies[self.settings] = "package:com.android.tv.settings.other"
        with self.assertRaisesRegex(tv.Problem, "unavailable"):
            self.cli("open", "about", "--apply")
        self.replies[self.settings] = "package:com.android.tv.settings"
        with patch.object(privacy.ReviewTV, "has_package", side_effect=self.switch_profile):
            with self.assertRaisesRegex(tv.Problem, "profile changed"):
                self.cli("open", "privacy", "--apply")

    def switch_profile(self, *args, **kwargs):
        self.replies[self.user] = "11"
        return True


if __name__ == "__main__":
    unittest.main()
