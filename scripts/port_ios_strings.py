#!/usr/bin/env python3
"""Port all iOS Localizable.xcstrings keys into Android string resources."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
XSTRINGS = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT.parent / "Bloom-iOS" / "Bloom" / "Localizable.xcstrings"
OUT_EN = ROOT / "app" / "src" / "main" / "res" / "values" / "strings_ios.xml"
OUT_RU = ROOT / "app" / "src" / "main" / "res" / "values-ru" / "strings_ios.xml"

PLACEHOLDER = re.compile(r"%(?:(\d+)\$)?(lld|ld|@|d|f|s)")
JAVA_KEYWORDS = {
    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
    "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
    "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
    "interface", "long", "native", "new", "package", "private", "protected", "public",
    "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
    "throw", "throws", "transient", "try", "void", "volatile", "while", "true", "false",
    "null", "in", "is", "object", "fun", "val", "var", "when", "typealias",
}


def slug(key: str) -> str:
    value = re.sub(r"[^a-z0-9]+", "_", key.lower()).strip("_")
    if not value:
        value = "string"
    if value[0].isdigit() or value in JAVA_KEYWORDS:
        value = "ios_" + value
    return value


def convert_placeholders(value: str) -> str:
    matches = list(PLACEHOLDER.finditer(value))
    if not matches:
        return value
    positional = len(matches) > 1 or any(m.group(1) for m in matches)
    index = 0
    out = []
    last = 0
    for m in matches:
        out.append(value[last:m.start()])
        index += 1
        spec = {"lld": "d", "ld": "d", "@": "s"}.get(m.group(2), m.group(2))
        number = m.group(1) or (str(index) if positional else None)
        out.append(f"%{number}${spec}" if number else f"%{spec}")
        last = m.end()
    out.append(value[last:])
    return "".join(out)


def escape_android(value: str) -> str:
    value = convert_placeholders(value)
    value = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    value = value.replace('"', '\\"').replace("'", "\\'")
    value = value.replace("\n", "\\n").replace("\r", "")
    if value.startswith("@") or value.startswith("?"):
        value = "\\" + value
    return value


def main() -> int:
    data = json.loads(XSTRINGS.read_text(encoding="utf-8"))
    strings = data["strings"]
    used: dict[str, str] = {}
    rows_en = []
    rows_ru = []
    for key in sorted(strings.keys()):
        entry = strings[key]
        locs = entry.get("localizations", {})
        en = locs.get("en", {}).get("stringUnit", {}).get("value", key)
        ru = locs.get("ru", {}).get("stringUnit", {}).get("value", en)
        name = slug(key)
        if name in used:
            n = 2
            while f"{name}_{n}" in used:
                n += 1
            name = f"{name}_{n}"
        used[name] = key
        rows_en.append(f'    <string name="{name}">{escape_android(en)}</string>')
        rows_ru.append(f'    <string name="{name}">{escape_android(ru)}</string>')

    header = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Generated from Bloom-iOS Localizable.xcstrings by scripts/port_ios_strings.py. -->\n"
        "<resources>\n"
    )
    OUT_EN.write_text(header + "\n".join(rows_en) + "\n</resources>\n", encoding="utf-8")
    OUT_RU.write_text(header + "\n".join(rows_ru) + "\n</resources>\n", encoding="utf-8")
    print(f"ported {len(used)} strings -> {OUT_EN} / {OUT_RU}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
