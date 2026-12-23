#!/usr/bin/env python3
"""Build a contact sheet from a screen recording and flag frame gaps > 24ms."""
import json
import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw

FRAME_BUDGET_MS = 24.0
MAX_TILES = 24


def probe_times(video: Path):
    cmd = [
        "ffprobe", "-v", "error", "-select_streams", "v:0",
        "-show_entries", "frame=pts_time", "-of", "json", str(video),
    ]
    data = json.loads(subprocess.check_output(cmd))
    return [float(f["pts_time"]) for f in data.get("frames", [])]


def main():
    if len(sys.argv) < 3:
        print("usage: anim_sheet.py <input.mp4> <output.png>", file=sys.stderr)
        return 1
    video, output = Path(sys.argv[1]), Path(sys.argv[2])
    times = probe_times(video)
    gaps = []
    for prev, cur in zip(times, times[1:]):
        ms = (cur - prev) * 1000.0
        if ms > FRAME_BUDGET_MS:
            gaps.append((cur, ms))

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        subprocess.check_call([
            "ffmpeg", "-v", "error", "-y", "-i", str(video),
            "-vf", "fps=12,scale=270:-1", str(tmp_path / "f_%04d.png"),
        ])
        frames = sorted(tmp_path.glob("f_*.png"))
        if not frames:
            print("no frames extracted", file=sys.stderr)
            return 1
        if len(frames) > MAX_TILES:
            step = len(frames) / MAX_TILES
            frames = [frames[int(i * step)] for i in range(MAX_TILES)]
        thumbs = [Image.open(f).convert("RGB") for f in frames]
        w, h = thumbs[0].size
        cols = min(6, len(thumbs))
        rows = (len(thumbs) + cols - 1) // cols
        sheet = Image.new("RGB", (cols * w, rows * h), "black")
        draw = ImageDraw.Draw(sheet)
        for i, im in enumerate(thumbs):
            x, y = (i % cols) * w, (i // cols) * h
            sheet.paste(im, (x, y))
            draw.text((x + 4, y + 4), str(i), fill="white")
        output.parent.mkdir(parents=True, exist_ok=True)
        sheet.save(output)

    print(f"frames={len(times)} dropped_gaps>{FRAME_BUDGET_MS:.0f}ms={len(gaps)}")
    for t, ms in gaps[:20]:
        print(f"  t={t:.3f}s gap={ms:.1f}ms")
    print(f"sheet={output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
