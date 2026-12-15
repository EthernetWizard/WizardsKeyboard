"""Audit a debug APK and both App Bundles, then export them to artifacts/."""
import hashlib
import os
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "android/app/build/outputs"
PKG = "com.ethernetwizard.wizardskeyboard"
ANDROID = "{http://schemas.android.com/apk/res/android}"
PACKAGES = {
    "wizards-keyboard-debug.apk": OUT / "apk/debug/app-debug.apk",
    "wizards-keyboard-debug.aab": OUT / "bundle/debug/app-debug.aab",
    "wizards-keyboard-release.aab": OUT / "bundle/release/app-release.aab",
}


def sdk_tool(sdk, name, directory):
    for candidate in (directory / name, Path(shutil.which(name) or "/")):
        if candidate.is_file() and os.access(candidate, os.X_OK):
            return str(candidate)
    raise SystemExit(f"Missing {name} under {sdk}. Install Android SDK build-tools and cmdline-tools.")


def inspect_manifest(xml, label, release):
    root = ET.fromstring(xml)
    if root.get("package") != PKG:
        raise SystemExit(f"{label}: wrong package")
    allowed = {"android.permission.RECORD_AUDIO", PKG + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"}
    permissions = {e.get(ANDROID + "name", "") for e in root if e.tag.startswith("uses-permission")}
    if permissions - allowed:
        raise SystemExit(f"{label}: unexpected permissions {sorted(permissions - allowed)}")
    app = root.find("application")
    if app is None or app.get(ANDROID + "allowBackup") != "false":
        raise SystemExit(f"{label}: require allowBackup=false")
    if release and app.get(ANDROID + "debuggable", "false") != "false":
        raise SystemExit(f"{label}: release is debuggable")
    services = [s for s in app.findall("service")
                if s.find(f"intent-filter/action[@{ANDROID}name='android.view.InputMethod']") is not None]
    if len(services) != 1:
        raise SystemExit(f"{label}: expected one IME service")
    service = services[0]
    if (service.get(ANDROID + "exported") != "true"
            or service.get(ANDROID + "permission") != "android.permission.BIND_INPUT_METHOD"
            or service.find(f"meta-data[@{ANDROID}name='android.view.im']") is None):
        raise SystemExit(f"{label}: invalid IME registration")
    print(f"{label}: IME binding, backup and permissions verified ({', '.join(sorted(permissions))})")
    return root.attrib[ANDROID + "versionCode"], root.attrib[ANDROID + "versionName"]


def inspect_bundle(bundle, tmp, aapt2, analyzer):
    # AAB manifests and XML resources use protobuf. Convert the base module's
    # manifest and resources with SDK aapt2 so apkanalyzer can read their values.
    with ZipFile(bundle) as src, ZipFile(tmp / "source.apk", "w") as proto:
        manifests = [p for p in src.namelist() if p.endswith("/manifest/AndroidManifest.xml")]
        if manifests != ["base/manifest/AndroidManifest.xml"]:
            raise SystemExit(f"{bundle.name}: unexpected modules {manifests}")
        proto.writestr("AndroidManifest.xml", src.read(manifests[0]))
        for path in src.namelist():
            if path == "base/resources.pb" or path.startswith("base/res/"):
                proto.writestr(path.removeprefix("base/"), src.read(path))
    converted = tmp / "binary.apk"
    subprocess.run([aapt2, "convert", tmp / "source.apk", "-o", converted,
                    "--output-format", "binary"], check=True)
    return subprocess.check_output([analyzer, "manifest", "print", converted])


def main():
    sdk = Path(os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT") or Path.home() / "Android/Sdk")
    tools = sdk / "build-tools" / os.getenv("ANDROID_BUILD_TOOLS_VERSION", "35.0.0")
    aapt2 = sdk_tool(sdk, "aapt2", tools)
    signer = sdk_tool(sdk, "apksigner", tools)
    analyzer = sdk_tool(sdk, "apkanalyzer", sdk / "cmdline-tools/latest/bin")
    artifacts = ROOT / "artifacts"
    artifacts.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=artifacts) as staging:
        tmp = Path(staging)
        versions = set()
        checksums = []
        for name, source in PACKAGES.items():
            if not source.is_file():
                raise SystemExit(f"Missing {source}. Build assembleDebug bundleDebug bundleRelease first.")
            package = tmp / name
            shutil.copyfile(source, package)
            if package.suffix == ".apk":
                subprocess.run([signer, "verify", package], check=True)
                xml = subprocess.check_output([analyzer, "manifest", "print", package])
                prefix = "assets/"
            else:
                xml = inspect_bundle(package, tmp, aapt2, analyzer)
                prefix = "base/assets/"
            versions.add(inspect_manifest(xml, name, name.endswith("release.aab")))
            with ZipFile(package) as archive:
                for directory in ["layouts", "themes"]:
                    for asset in (ROOT / "shared" / directory).glob("*.json"):
                        if archive.read(prefix + directory + "/" + asset.name) != asset.read_bytes():
                            raise SystemExit(f"{name}: stale asset {asset.name}")
            digest = hashlib.sha256(package.read_bytes()).hexdigest()
            checksums.append(f"{digest}  {name}\n")
        if len(versions) != 1:
            raise SystemExit(f"Package versions disagree: {versions}")
        (tmp / "SHA256SUMS.txt").write_text("".join(checksums))
        for name in [*PACKAGES, "SHA256SUMS.txt"]:
            (tmp / name).replace(artifacts / name)
    print(f"Verified packages and SHA-256 checksums saved in {artifacts}")


if __name__ == "__main__":
    main()
