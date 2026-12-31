#!/usr/bin/env python3
"""Build and try a TV preview. No changes to Home, no device discovery."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parent
APP = ROOT / "app"
BUILD = ROOT / "build"
LOCAL = ROOT / ".local"
APK = BUILD / "preview.apk"
PACKAGE = "org.makemytvmine.preview"
ACTIVITY = PACKAGE + "/.Home"
ANDROID = "{http://schemas.android.com/apk/res/android}"
EXE = ".exe" if os.name == "nt" else ""
PLAN = """Make My TV Mine
  1. python3 tv.py doctor                  Check local tools.
  2. python3 tv.py build                   Build a signed preview locally.
  3. python3 tv.py check --serial SERIAL   Identify one authorized Android TV.
  4. python3 tv.py install --serial SERIAL Preview installing and opening the app.
  5. python3 tv.py remove --serial SERIAL  Preview removing the app and its data.

Add --apply to install or remove only after the owner approves the action.
On Windows use py -3 in place of python3. See SETUP.md for pairing and recovery."""


class Problem(Exception):
    """A recoverable setup error."""


def run(*args, timeout=120, env=None):
    try:
        result = subprocess.run([str(a) for a in args], capture_output=True, timeout=timeout,
                                env=env, text=True, errors="replace", check=False)
    except subprocess.TimeoutExpired:
        raise Problem("Command timed out. Check the TV and its connection before retrying.")
    if result.returncode:
        detail = (result.stderr or result.stdout).strip()
        raise Problem(detail[-1200:] or f"{Path(args[0]).name} failed")
    return result.stdout.strip()


def sdk_home():
    for name in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        if os.environ.get(name):
            return Path(os.environ[name]).expanduser().resolve()
    for path in ("Library/Android/sdk", "Android/Sdk", "AppData/Local/Android/Sdk"):
        if (Path.home() / path).is_dir():
            return Path.home() / path
    raise Problem("Set ANDROID_HOME to the Android SDK directory. See SETUP.md.")


def adb_tool():
    found = shutil.which("adb")
    if found:
        return Path(found)
    adb = sdk_home() / "platform-tools" / ("adb" + EXE)
    if not adb.is_file():
        raise Problem("Install Android SDK Platform-Tools.")
    return adb


def latest(folder, pattern, minimum):
    choices = {}
    for directory in folder.glob("*"):
        match = re.fullmatch(pattern, directory.name)
        if directory.is_dir() and match:
            version = tuple(int(n) for n in match.groups())
            if version[0] >= minimum:
                choices[version] = directory
    if not choices:
        raise Problem(f"Install a stable {folder.name} version {minimum} or newer.")
    return choices[max(choices)]


def toolchain():
    if os.environ.get("JAVA_HOME"):
        jdk = Path(os.environ["JAVA_HOME"]).expanduser().resolve() / "bin"
    elif shutil.which("javac"):
        jdk = Path(shutil.which("javac")).resolve().parent
    else:
        raise Problem("Install JDK 17 and set JAVA_HOME.")
    sdk = sdk_home()
    platform = latest(sdk / "platforms", r"android-(\d+)", 30)
    tools = latest(sdk / "build-tools", r"(\d+)\.(\d+)\.(\d+)", 35)
    files = dict(java=jdk / ("java" + EXE), javac=jdk / ("javac" + EXE),
                 keytool=jdk / ("keytool" + EXE), android=platform / "android.jar",
                 aapt=tools / ("aapt2" + EXE), align=tools / ("zipalign" + EXE),
                 dex=tools / "lib/d8.jar", signer=tools / "lib/apksigner.jar")
    for tool in files.values():
        if not tool.is_file():
            raise Problem(f"Missing {tool.name}. Check JAVA_HOME and ANDROID_HOME.")
    version = run(files["javac"], "-version")
    if not re.search(r"javac (?:1[7-9]|[2-9]\d)\b", version):
        raise Problem("Use JDK 17 or newer.")
    print(f"{version}, {platform.name}, Build Tools {tools.name}")
    return files


def signing_key(tool):
    LOCAL.mkdir(mode=0o700, exist_ok=True)
    store, password = LOCAL / "preview.p12", LOCAL / "signing.pass"
    if store.exists() != password.exists():
        raise Problem("Signing files are incomplete. Restore both from your private backup.")
    if not store.exists():
        with tempfile.TemporaryDirectory(dir=LOCAL) as tmp:
            new = Path(tmp) / store.name
            secret = secrets.token_hex(32)
            run(tool, "-genkeypair", "-keystore", new, "-alias", "preview",
                "-storetype", "PKCS12", "-storepass:env", "PREVIEW_PASS",
                "-keyalg", "RSA", "-keysize", "2048", "-validity", "10000",
                "-dname", "CN=Local TV Preview", "-noprompt",
                env=dict(os.environ, PREVIEW_PASS=secret))
            with password.open("x", encoding="ascii") as stream:
                stream.write(secret + "\n")
            new.replace(store)
    return store, password


def manifest_check():
    manifest = ET.parse(APP / "AndroidManifest.xml").getroot()
    categories = {c.get(ANDROID + "name") for c in manifest.iter("category")}
    if (manifest.get("package") != PACKAGE or "android.intent.category.HOME" in categories
            or "android.intent.category.LEANBACK_LAUNCHER" not in categories
            or any(node.tag.startswith("uses-permission") for node in manifest)):
        raise Problem("Expected the permission-free TV preview with its original package.")


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def build():
    manifest_check()
    t = toolchain()
    BUILD.mkdir(mode=0o700, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=BUILD) as tmp:
        work = Path(tmp)
        classes = work / "classes"
        classes.mkdir()
        run(t["javac"], "-proc:none", "--release", "8", "-encoding", "UTF-8",
            "-classpath", t["android"], "-d", classes, *sorted((APP / "src").rglob("*.java")))
        run(t["java"], "-cp", t["dex"], "com.android.tools.r8.D8",
            "--min-api", "26", "--lib", t["android"], "--output", work,
            *sorted(classes.rglob("*.class")))
        resources = []
        if (APP / "res").is_dir():
            resources.append(work / "res.zip")
            run(t["aapt"], "compile", "--dir", APP / "res", "-o", resources[0])
        raw = work / "raw.apk"
        run(t["aapt"], "link", "--manifest", APP / "AndroidManifest.xml",
            "-I", t["android"], "-o", raw, *resources)
        with zipfile.ZipFile(raw, "a") as archive:
            archive.write(work / "classes.dex", "classes.dex")
        aligned, signed = work / "aligned.apk", work / "signed.apk"
        run(t["align"], "4", raw, aligned)
        store, password = signing_key(t["keytool"])
        signer = (t["java"], "-jar", t["signer"])
        run(*signer, "sign", "--ks", store, "--ks-pass", "file:" + str(password),
            "--out", signed, aligned)
        run(*signer, "verify", signed)
        if run(t["aapt"], "dump", "packagename", signed) != PACKAGE:
            raise Problem("Unexpected APK package.")
        signed.replace(APK)
        (LOCAL / "build.sha256").write_text(digest(APK), encoding="ascii")
    print("Verified build/preview.apk. Keep the signing files in .local/ private.")


class TV:
    def __init__(self, serial):
        if not serial or not re.fullmatch(r"[A-Za-z0-9_\[][A-Za-z0-9_.:\[\]%-]{0,255}", serial):
            raise Problem("Pass one exact serial from adb devices.")
        self.adb = adb_tool()
        self.serial = serial

    def call(self, *args):
        return run(self.adb, "-s", self.serial, *args)

    def check(self):
        try:
            ready = self.call("get-state") == "device"
        except Problem:
            ready = False
        if not ready:
            raise Problem("The selected device is offline or unauthorized. Check adb devices.")
        api = self.call("shell", "getprop", "ro.build.version.sdk")
        features = set(self.call("shell", "pm", "list", "features").splitlines())
        if not features.intersection({"feature:android.software.leanback",
                                      "feature:android.hardware.type.television"}):
            raise Problem("No Android TV feature found. Stop and confirm the target.")
        if not api.isdecimal() or int(api) < 26:
            raise Problem("This preview requires API 26 or newer.")
        self.api = int(api)
        self.user = self.call("shell", "am", "get-current-user")
        if not re.fullmatch(r"[0-9]+", self.user):
            raise Problem("Cannot determine the active TV profile.")
        for prop in ("ro.product.manufacturer", "ro.product.model"):
            label = self.call("shell", "getprop", prop)
            if not label or not label.isprintable():
                raise Problem("Cannot verify this device's identity.")
            print(prop.split(".")[-1].title(), label[:100])
        print(f"Android TV feature present, API {api}, profile {self.user}.")

    def installed(self):
        entries = self.call("shell", "pm", "list", "packages", "--user", self.user, PACKAGE)
        if entries and not all(line.startswith("package:") for line in entries.splitlines()):
            raise Problem("Could not verify installed packages.")
        return "package:" + PACKAGE in entries.splitlines()

    def installed_hash(self):
        entry = self.call("shell", "pm", "path", "--user", self.user, PACKAGE)
        if not re.fullmatch(r"package:/data/app/[A-Za-z0-9_~+=./-]+/base\.apk", entry):
            raise Problem("Unexpected installation. Use TV Settings to inspect the app.")
        measured = self.call("shell", "sha256sum", entry[len("package:"):])
        if not re.fullmatch(r"[a-f0-9]{64}\s+[^\n]+", measured):
            raise Problem("Could not verify the installed APK.")
        return measured[:64]

    def act(self, action, apply):
        self.check()
        present = self.installed()
        print("Preview app", "installed." if present else "absent.")
        if action == "check":
            return
        if action == "install":
            if present:
                raise Problem("Already installed. Open the preview from Apps. No replacement attempted.")
            print("Plan to install and open", PACKAGE)
        else:
            if not present:
                return
            print("Plan to uninstall", PACKAGE, "and delete its app data for this profile.")
        if not apply:
            print("Dry run. Confirm the TV with the owner before adding --apply.")
            return
        if action == "install":
            record = LOCAL / "build.sha256"
            if not APK.is_file() or not record.is_file() or digest(APK) != record.read_text().strip():
                raise Problem("Build a fresh local preview with tv.py build first.")
            fingerprint = digest(APK)
            # Android 8 rejects replacements by default. On 9+ request that behavior.
            flags = ["-R"] if self.api >= 28 else []
            result = self.call("install", "--user", self.user, *flags, APK)
            if "Success" not in result or not self.installed():
                raise Problem("Installation was not confirmed. Check the TV.")
            (LOCAL / (fingerprint + ".installed")).touch()
            if self.installed_hash() != fingerprint:
                raise Problem("Unexpected installed APK. Open TV Settings to inspect it.")
            output = self.call("shell", "am", "start", "-W", "--user", self.user, "-n", ACTIVITY)
            if "Status: ok" not in output:
                raise Problem("Installed. Open Make My TV Mine manually from Apps.")
            print("Launch accepted. Check the screen and test the physical Home button.")
        else:
            if not (LOCAL / (self.installed_hash() + ".installed")).is_file():
                raise Problem("No matching local install receipt. Use TV Settings to inspect the app.")
            result = self.call("shell", "pm", "uninstall", "--user", self.user, PACKAGE)
            if "Success" not in result or self.installed():
                raise Problem("Removal was not confirmed. Check TV Settings.")
            print("Removed the preview for this profile.")


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__, allow_abbrev=False)
    subs = parser.add_subparsers(dest="command")
    for name in ("doctor", "build", "check", "install", "remove"):
        cmd = subs.add_parser(name, allow_abbrev=False)
        if name in ("check", "install", "remove"):
            cmd.add_argument("--serial", required=True, help="Exact serial from adb devices")
        if name in ("install", "remove"):
            cmd.add_argument("--apply", action="store_true", help="Perform the approved action")
    args = parser.parse_args(argv)
    if args.command is None:
        print(PLAN)
    elif args.command == "doctor":
        toolchain()
        print(run(adb_tool(), "version").splitlines()[0])
    elif args.command == "build":
        build()
    else:
        TV(args.serial).act(args.command, getattr(args, "apply", False))


if __name__ == "__main__":
    if os.name == "posix":
        os.umask(0o077)
    try:
        main()
    except (Problem, OSError, ET.ParseError) as exc:
        sys.exit(f"Stopped. {exc}")
