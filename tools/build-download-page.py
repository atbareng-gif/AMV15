#!/usr/bin/env python3
"""Create a self-contained download page for the built deliverables."""

import base64
import hashlib
from html import escape
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUTPUT_DIR = ROOT / "generated-artifacts"
FILES = [
    (
        "AshtonModder-v1.5-debug.apk",
        "application/vnd.android.package-archive",
        "Android app",
        "Debug-signed for testing. Minimum Android version: 4.0.4 (API 15).",
    ),
    (
        "AshtonModder-Safe-Reference.zip",
        "application/zip",
        "Safe reference ZIP",
        "Backup guidance and a manifest only. Not flashable; stock recovery will not install it.",
    ),
]


def make_card(name: str, mime: str, title: str, description: str) -> str:
    content = (OUTPUT_DIR / name).read_bytes()
    encoded = base64.b64encode(content).decode("ascii")
    checksum = hashlib.sha256(content).hexdigest()
    uri = f"data:{mime};base64,{encoded}"
    return f"""
      <article class="file">
        <div class="file-type">{escape(title)}</div>
        <h2>{escape(name)}</h2>
        <p>{escape(description)}</p>
        <a class="download" href="{uri}" download="{escape(name)}">Download</a>
        <p class="checksum">SHA-256<br><code>{checksum}</code></p>
      </article>
    """


def main() -> None:
    cards = "\n".join(make_card(*item) for item in FILES)
    page = f"""<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>AshtonModder v1.5 downloads</title>
  <style>
    :root {{ color-scheme: dark; font-family: Arial, sans-serif; background: #101419; color: #eaf0f5; }}
    body {{ margin: 0; padding: 32px 18px; }}
    main {{ max-width: 720px; margin: auto; }}
    h1 {{ margin: 0 0 8px; font-size: 28px; }}
    .intro {{ color: #aab6c2; line-height: 1.55; }}
    .files {{ display: grid; gap: 14px; margin-top: 24px; }}
    .file {{ padding: 18px; border: 1px solid #2b3743; border-radius: 4px; background: #18212b; }}
    .file-type {{ color: #33b5e5; font-size: 12px; font-weight: bold; text-transform: uppercase; }}
    h2 {{ margin: 8px 0; font-size: 18px; overflow-wrap: anywhere; }}
    p {{ color: #aab6c2; line-height: 1.5; }}
    .download {{ display: inline-block; padding: 11px 16px; border-radius: 3px; background: #33b5e5; color: #101419; font-weight: bold; text-decoration: none; }}
    .checksum {{ margin-bottom: 0; font-size: 12px; }}
    code {{ overflow-wrap: anywhere; }}
    .warning {{ margin-top: 22px; padding: 14px; border: 1px solid #ffb74d; border-radius: 4px; color: #ffcf8a; line-height: 1.5; }}
  </style>
</head>
<body>
  <main>
    <h1>AshtonModder v1.5</h1>
    <p class="intro">Downloads for Samsung SCH-S738C on Android 4.0.4–4.4. The APK is a debug build for testing and is not Samsung-signed.</p>
    <section class="files">{cards}
    </section>
    <div class="warning"><strong>Recovery safety:</strong> Samsung stock recovery requires a package signed by a key it trusts. The reference ZIP is documentation only and cannot be installed. This app does not bypass signature checks or perform device-changing actions.</div>
  </main>
</body>
</html>
"""
    output = OUTPUT_DIR / "AshtonModder-v1.5-downloads.html"
    output.write_text(page, encoding="utf-8")
    print(f"Created {output}")


if __name__ == "__main__":
    main()
