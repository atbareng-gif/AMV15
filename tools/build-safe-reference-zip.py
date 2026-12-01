#!/usr/bin/env python3
"""Build AshtonModder's documentation-only reference ZIP."""

from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "reference-package"
OUTPUT = ROOT / "generated-artifacts" / "AshtonModder-Safe-Reference.zip"


def main() -> None:
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(OUTPUT, "w", compression=ZIP_DEFLATED) as archive:
        for source in sorted(ASSETS.iterdir()):
            if source.is_file():
                archive.write(source, source.name)
    print(f"Created {OUTPUT}")


if __name__ == "__main__":
    main()
