#!/usr/bin/env python3
"""Convert Bloom-iOS SVG iconsets into Android vector drawables and a BloomIcons map."""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT.parent / "Bloom-iOS" / "Bloom" / "Assets.xcassets"
OUT_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable"
MAP_FILE = ROOT / "app" / "src" / "main" / "java" / "pw" / "ephmrl" / "bloom" / "ui" / "theme" / "BloomIcons.kt"

PATH_RE = re.compile(r"<path\b([^>]*)/?>", re.S)
ATTR_RE = re.compile(r'([a-zA-Z-]+)\s*=\s*"([^"]*)"')


def attr(attrs: str, name: str, default: str = "") -> str:
    m = ATTR_RE.search(attrs)
    for a in ATTR_RE.finditer(attrs):
        if a.group(1) == name:
            return a.group(2)
    return default


def convert(svg: str) -> str:
    paths = []
    for m in PATH_RE.finditer(svg):
        attrs = m.group(1)
        d = attr(attrs, "d")
        if not d:
            continue
        fill = attr(attrs, "fill", "black")
        fill_rule = attr(attrs, "fill-rule")
        opacity = attr(attrs, "fill-opacity", "1")
        color = "#FF000000" if fill not in ("none", "transparent") else "#00000000"
        extra = ""
        if fill_rule in ("evenodd", "nonzero"):
            extra += f'\n        android:fillType="{fill_rule}"'
        if opacity not in ("", "1"):
            extra += f'\n        android:fillAlpha="{opacity}"'
        paths.append(
            "    <path\n"
            f'        android:fillColor="{color}"{extra}\n'
            f'        android:pathData="{d}" />'
        )
    body = "\n".join(paths)
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp"\n'
        '    android:height="24dp"\n'
        '    android:viewportWidth="24"\n'
        '    android:viewportHeight="24">\n'
        f"{body}\n"
        "</vector>\n"
    )


def main() -> int:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    MAP_FILE.parent.mkdir(parents=True, exist_ok=True)
    entries = []
    for imageset in sorted(ASSETS.glob("*.imageset")):
        svgs = list(imageset.glob("*.svg"))
        if not svgs:
            continue
        ios_name = imageset.name[: -len(".imageset")]
        res_name = "ic_ios_" + re.sub(r"[^a-z0-9]+", "_", ios_name.lower()).strip("_")
        (OUT_DIR / f"{res_name}.xml").write_text(convert(svgs[0].read_text(encoding="utf-8")), encoding="utf-8")
        entries.append((ios_name, res_name))

    lines = [
        "package pw.ephmrl.bloom.ui.theme",
        "",
        "import androidx.annotation.DrawableRes",
        "import pw.ephmrl.bloom.R",
        "",
        "/** iOS asset catalog icons mapped to Android vector drawables. */",
        "object BloomIcons {",
    ]
    for ios_name, res_name in entries:
        prop = re.sub(r"[^a-z0-9]+", "_", ios_name.lower()).strip("_")
        lines.append(f"    val {prop}: Int = R.drawable.{res_name}")
    lines += [
        "",
        "    val byName: Map<String, Int> = mapOf(",
    ]
    for ios_name, res_name in entries:
        lines.append(f'        "{ios_name}" to R.drawable.{res_name},')
    lines += ["    )", "}", ""]
    MAP_FILE.write_text("\n".join(lines), encoding="utf-8")
    print(f"ported {len(entries)} icons -> {OUT_DIR} and {MAP_FILE}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
