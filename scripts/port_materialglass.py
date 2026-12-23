#!/usr/bin/env python3
"""Port MaterialGlass engine and components into the :materialglass library module."""
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT.parent / "MaterialGlass" / "app" / "src" / "main"
BASE = SRC / "java" / "dev" / "supergooey" / "materialglass"
OUT_JAVA = ROOT / "materialglass" / "src" / "main" / "java" / "pw" / "ephmrl" / "bloom" / "glass"

OLD = "dev.supergooey.materialglass"
NEW = "pw.ephmrl.bloom.glass"


def port_file(src: Path, dst: Path, kind: str) -> None:
    text = src.read_text(encoding="utf-8")
    text = text.replace(f"package {OLD}.{kind}", f"package {NEW}.{kind}")
    text = text.replace(f"{OLD}.glass", f"{NEW}.glass")
    text = text.replace(f"{OLD}.components", f"{NEW}.components")
    text = text.replace(f"{OLD}.R", f"{NEW}.R")
    dst.parent.mkdir(parents=True, exist_ok=True)
    dst.write_text(text, encoding="utf-8")


def strip_icons(text: str) -> str:
    lines = []
    for line in text.splitlines():
        if "androidx.compose.material.icons" in line:
            continue
        line = line.replace("Icons.Filled.Add", "GlassIcons.Add")
        line = line.replace("Icons.Filled.KeyboardArrowDown", "GlassIcons.KeyboardArrowDown")
        line = line.replace("Icons.Filled.PlayArrow", "GlassIcons.PlayArrow")
        line = line.replace("Icons.Filled.Pause", "GlassIcons.Pause")
        line = line.replace("Icons.Filled.Forward10", "GlassIcons.Forward10")
        line = line.replace("Icons.Filled.Replay10", "GlassIcons.Replay10")
        lines.append(line)
    return "\n".join(lines) + "\n"


def main() -> int:
    for kind in ("glass", "components"):
        for f in sorted((BASE / kind).glob("*.kt")):
            dst = OUT_JAVA / kind / f.name
            port_file(f, dst, kind)
            if kind == "components":
                dst.write_text(strip_icons(dst.read_text(encoding="utf-8")), encoding="utf-8")

    # Resources referenced by GlassFloatingToolbar.
    drawables = ROOT / "materialglass" / "src" / "main" / "res" / "drawable"
    drawables.mkdir(parents=True, exist_ok=True)
    for name in ("ic_add.xml",):
        src = SRC / "res" / "drawable" / name
        if src.exists():
            shutil.copyfile(src, drawables / name)

    icons_kt = OUT_JAVA / "components" / "GlassIcons.kt"
    icons_kt.write_text('''package pw.ephmrl.bloom.glass.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.addPath
import androidx.compose.ui.unit.dp

/** Minimal custom vectors for MaterialGlass components (no material-icons-extended). */
object GlassIcons {
    private fun vector(name: String, pathData: String): ImageVector {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black),
        ).build()
    }

    val Add: ImageVector by lazy {
        vector("Add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z")
    }
    val KeyboardArrowDown: ImageVector by lazy {
        vector("KeyboardArrowDown", "M7.41 8.59L12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z")
    }
    val PlayArrow: ImageVector by lazy {
        vector("PlayArrow", "M8 5v14l11-7z")
    }
    val Pause: ImageVector by lazy {
        vector("Pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z")
    }
    val Replay10: ImageVector by lazy {
        vector(
            "Replay10",
            "M12 5V1L7 6l5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6H4c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8z",
        )
    }
    val Forward10: ImageVector by lazy {
        vector(
            "Forward10",
            "M12 5V1l5 5-5 5V7c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6h2c0 4.42-3.58 8-8 8s-8-3.58-8-8 3.58-8 8-8z",
        )
    }
}
''', encoding="utf-8")
    print("ported MaterialGlass engine + components")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
