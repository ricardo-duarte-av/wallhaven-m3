#!/usr/bin/env python3
"""Refreshes the generated parts of README.md. CI runs this; the rest of the file is hand-written.

    scripts/update_readme.py                  redraw the screenshots table
    scripts/update_readme.py --build build-7  also point at a new build
    scripts/update_readme.py --release v0.1.0 also point at a new release
"""
import argparse
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
README = ROOT / "README.md"
SHOTS = ROOT / "screenshots"
RELEASES = "https://github.com/ricardo-duarte-av/wallhaven-m3/releases/tag"
COLUMNS = {"phone": (4, 200), "tablet": (2, 400)}


def replace(text, name, body):
    pattern = re.compile(f"(<!-- {name}:start -->).*?(<!-- {name}:end -->)", re.S)
    if not pattern.search(text):
        raise SystemExit(f"README.md has no {name} markers")
    return pattern.sub(lambda m: f"{m[1]}{body}{m[2]}", text)


def screenshots():
    parts = []
    for device, (columns, width) in COLUMNS.items():
        images = sorted(i for i in (SHOTS / device).glob("*.png") if "loading" not in i.stem)
        if not images:
            continue
        cells = []
        for image in images:
            # 05_explore_dark.png -> Explore dark
            label = image.stem.split("_", 1)[-1].replace("_", " ").capitalize()
            path = image.relative_to(ROOT).as_posix()
            cells.append(f'<td align="center"><img src="{path}" width="{width}" alt="{label}"><br>{label}</td>')
        rows = [cells[i:i + columns] for i in range(0, len(cells), columns)]
        table = "\n".join("<tr>" + "".join(row) + "</tr>" for row in rows)
        parts.append(f"### {device.capitalize()}\n\n<table>\n{table}\n</table>")
    if not parts:
        return "\n"
    return "\n## Screenshots\n\nThe artwork is generated, not from Wallhaven.\n\n" + "\n\n".join(parts) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--build")
    parser.add_argument("--release")
    args = parser.parse_args()
    text = README.read_text()
    for name, tag in (("build", args.build), ("release", args.release)):
        if tag:
            if not re.fullmatch(r"[\w.+-]+", tag):
                raise SystemExit(f"Unexpected tag: {tag}")
            text = replace(text, name, f"[{tag}]({RELEASES}/{tag})")
    README.write_text(replace(text, "screenshots", screenshots()))


if __name__ == "__main__":
    main()
