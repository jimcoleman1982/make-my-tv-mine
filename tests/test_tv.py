"""Exercise the deployment path with a fake transport. Never start ADB."""
import contextlib
import io
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

import tv


class TVTests(unittest.TestCase):
    def setUp(self):
        work = tempfile.TemporaryDirectory()
        self.addCleanup(work.cleanup)
        self.root = Path(work.name)
        self.apk = self.root / "preview.apk"
        self.apk.write_bytes(b"example signed bytes")
        self.fingerprint = tv.digest(self.apk)
        (self.root / "build.sha256").write_text(self.fingerprint)
        self.log = []
        self.present = False
        self.feature = "feature:android.software.leanback"
        self.state = "device"
        self.api = "30"
        self.context = contextlib.ExitStack()
        self.addCleanup(self.context.close)
        self.context.enter_context(patch.multiple(tv, APK=self.apk, LOCAL=self.root))
        self.context.enter_context(patch.object(tv, "adb_tool", return_value="adb"))
        self.context.enter_context(patch.object(tv, "run", side_effect=self.transport))
        self.context.enter_context(contextlib.redirect_stdout(io.StringIO()))
        self.context.enter_context(contextlib.redirect_stderr(io.StringIO()))

    def transport(self, cmd, flag, target, *args):
        self.assertEqual((cmd, flag, target), ("adb", "-s", "tv-1"))
        self.log.append(args)
        if args == ("get-state",):
            return self.state
        if args == ("shell", "getprop", "ro.build.version.sdk"):
            return self.api
        if args == ("shell", "pm", "list", "features"):
            return self.feature
        if args == ("shell", "am", "get-current-user"):
            return "10"
        if args[:2] == ("shell", "getprop"):
            return "Example"
        if args == ("shell", "pm", "list", "packages", "--user", "10", tv.PACKAGE):
            return "package:" + tv.PACKAGE if self.present else ""
        if args == ("shell", "pm", "path", "--user", "10", tv.PACKAGE):
            return "package:/data/app/~~X=/preview-1==/base.apk"
        if args == ("shell", "sha256sum", "/data/app/~~X=/preview-1==/base.apk"):
            return self.fingerprint + "  /data/app/~~X=/preview-1==/base.apk"
        if args[0] == "install":
            flags = ("-R",) if int(self.api) >= 28 else ()
            self.assertEqual(args, ("install", "--user", "10", *flags, self.apk))
            self.present = True
            return "Success"
        if args == ("shell", "am", "start", "-W", "--user", "10", "-n", tv.ACTIVITY):
            return "Status: ok"
        if args == ("shell", "pm", "uninstall", "--user", "10", tv.PACKAGE):
            self.present = False
            return "Success"
        self.fail(f"Unexpected command {args}")

    def cli(self, action, *flags):
        tv.main([action, "--serial", "tv-1", *flags])

    def test_default_and_missing_target(self):
        tv.main([])
        for action in ["check", "install", "remove"]:
            with self.assertRaises(SystemExit):
                tv.main([action])
        for target in ["", "-d", "unknown target"]:
            with self.assertRaises(tv.Problem):
                tv.TV(target)
        self.assertEqual(self.log, [])

    def test_unauthorized(self):
        self.state = "unauthorized"
        with self.assertRaises(tv.Problem):
            self.cli("install", "--apply")
        self.assertEqual(self.log, [("get-state",)])

    def test_wrong_platform_and_old_api(self):
        self.feature = "feature:android.hardware.touchscreen"
        with self.assertRaises(tv.Problem):
            self.cli("install", "--apply")
        self.feature = "feature:android.hardware.type.television"
        self.api = "25"
        with self.assertRaises(tv.Problem):
            self.cli("install", "--apply")
        self.assertFalse(self.present)

    def test_dry_runs(self):
        self.cli("check")
        self.cli("install")
        self.assertFalse(self.present)
        self.present = True
        self.cli("remove")
        self.assertTrue(self.present)

    def test_local_build_required(self):
        self.apk.write_bytes(b"different file")
        with self.assertRaises(tv.Problem):
            self.cli("install", "--apply")
        self.assertFalse(self.present)

    def test_do_not_replace_or_remove_unknown_app(self):
        self.present = True
        for action in ["install", "remove"]:
            with self.assertRaises(tv.Problem):
                self.cli(action, "--apply")
        self.assertTrue(self.present)

    def test_recheck_before_removal(self):
        self.cli("install", "--apply")
        self.fingerprint = "f" * 64
        with self.assertRaises(tv.Problem):
            self.cli("remove", "--apply")
        self.assertTrue(self.present)

    def test_preview_and_rollback(self):
        for self.api in ["26", "30", "35"]:
            self.cli("install", "--apply")
            self.assertTrue(self.present)
            self.cli("remove", "--apply")
            self.assertFalse(self.present)

    def test_source_manifest(self):
        tv.manifest_check()


if __name__ == "__main__":
    unittest.main()
