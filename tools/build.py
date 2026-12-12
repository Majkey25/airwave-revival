"""Build the separate, removable APKs using local Windows Android build tools."""

import argparse
import os
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

from capture import ROOT


def run(*command: str | Path) -> None:
    subprocess.run(command, check=True, timeout=120)


def build(app: str, sdk: Path, openssl: Path) -> None:
    tools = sdk / "build-tools/36.0.0"
    android = sdk / "platforms/android-36/android.jar"
    src = ROOT / "apps" / app
    out = ROOT / "apps" / f"{app}.apk"
    signing = ROOT / "backups" / "local-signing"
    signing.mkdir(parents=True, exist_ok=True)
    key, cert = signing / "local.pk8", signing / "local.crt"
    scratch = ROOT / ".reference/tmp"
    scratch.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=scratch) as work:
        tmp = Path(work)
        if not key.exists() and not cert.exists():
            run(
                openssl,
                "genpkey",
                "-algorithm",
                "RSA",
                "-pkeyopt",
                "rsa_keygen_bits:2048",
                "-quiet",
                "-outform",
                "DER",
                "-out",
                tmp / "key.der",
            )
            run(
                openssl,
                "req",
                "-new",
                "-x509",
                "-keyform",
                "DER",
                "-key",
                tmp / "key.der",
                "-days",
                "7300",
                "-subj",
                "/CN=Airwave Local",
                "-out",
                cert,
            )
            run(
                openssl,
                "pkcs8",
                "-topk8",
                "-inform",
                "DER",
                "-in",
                tmp / "key.der",
                "-nocrypt",
                "-outform",
                "DER",
                "-out",
                key,
            )
        classes = tmp / "classes"
        classes.mkdir()
        run(
            "javac",
            "-encoding",
            "UTF-8",
            "-source",
            "8",
            "-target",
            "8",
            "-bootclasspath",
            os.pathsep.join(map(str, [android, tools / "core-lambda-stubs.jar"])),
            "-d",
            classes,
            *sorted(src.glob("*.java")),
            *(
                [ROOT / "apps/shared/TripTransfer.java"]
                if app in ("link", "phone")
                else []
            ),
            *(
                [ROOT / "apps/shared/TrailStyle.java"]
                if app in ("hud", "phone")
                else []
            ),
        )
        run(
            "java",
            "-cp",
            tools / "lib/d8.jar",
            "com.android.tools.r8.D8",
            "--min-api",
            "26" if app == "phone" else "16",
            "--lib",
            android,
            "--output",
            tmp,
            *sorted(classes.rglob("*.class")),
        )
        assets = tmp / "assets"
        assets.mkdir()
        if app == "hud":
            resorts = assets / "resorts"
            resorts.mkdir()
            for item in sorted((ROOT / "maps").glob("*.json")):
                shutil.copyfile(item, resorts / item.name)
        if app == "phone":
            shutil.copyfile(ROOT / "maps/world.awm", assets / "world.awm")
            for guide in ("PHONE.md", "PHONE_CS.md"):
                shutil.copyfile(ROOT / "docs" / guide, assets / guide)
        unsigned = tmp / "unsigned.apk"
        run(
            tools / "aapt.exe",
            "package",
            "-f",
            "-M",
            src / "AndroidManifest.xml",
            "-A",
            assets,
            "-I",
            android,
            "-F",
            unsigned,
        )
        with zipfile.ZipFile(unsigned, "a") as apk:
            apk.write(
                tmp / "classes.dex", "classes.dex", compress_type=zipfile.ZIP_DEFLATED
            )
        run(tools / "zipalign.exe", "4", unsigned, tmp / "aligned.apk")
        signer = ["java", "-jar", tools / "lib/apksigner.jar"]
        run(
            *signer,
            "sign",
            "--key",
            key,
            "--cert",
            cert,
            "--v4-signing-enabled",
            "false",
            "--out",
            tmp / "app.apk",
            tmp / "aligned.apk",
        )
        run(*signer, "verify", "--verbose", tmp / "app.apk")
        (tmp / "app.apk").replace(out)
        print(f"{out.name} | {out.stat().st_size} bytes")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("app", choices=["hud", "link", "phone", "offline"])
    parser.add_argument(
        "--sdk", type=Path, default=Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk"
    )
    parser.add_argument(
        "--openssl", type=Path, default=Path("C:/Program Files/Git/usr/bin/openssl.exe")
    )
    args = parser.parse_args()
    build(args.app, args.sdk, args.openssl)
