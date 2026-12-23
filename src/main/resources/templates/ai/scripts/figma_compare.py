"""Compare a Figma frame export with a phone screenshot of the same screen, for the figma_screen skill.

The Figma PNG is scaled to the screenshot's width (one factor, aspect kept), the system bars can be cut from both,
and the script writes what a person or an agent needs to find the differences:

    side_by_side.png   Figma | device
    overlay.png        the device over Figma at 50 %: a shifted edge shows twice
    diff.png           the device dimmed, every pixel that differs in red
    boxes.png          the device with a numbered box round each area that differs
    report.json        sizes, scale, how much differs, and each box in px and dp (largest first)

Usage (from the project root):
    python ai/src/main/java/ai/scripts/figma_compare.py <figma.png> <device.png> --out build/figma/<screen>
        [--density 440] [--cut-top 0] [--cut-bottom 0] [--figma-cut-top 0] [--figma-cut-bottom 0]
        [--threshold 32] [--cell 8]

    --density           the phone's dpi (adb shell wm density), so boxes are also given in dp
    --cut-top/bottom    px to cut from the screenshot (the status / navigation bar when Figma has none)
    --figma-cut-*       px to cut from the Figma export (a status bar drawn in the frame)
    --threshold         how far apart two pixels may be (0-255, per channel) before they count as different
    --cell              the size of the grid squares differences are grouped in, in px

Example:
    python ai/src/main/java/ai/scripts/figma_compare.py build/figma/settings/figma.png \
        build/figma/settings/device.png --out build/figma/settings --density 440 --cut-top 63

Needs: Python 3, Pillow (pip install pillow). Writes only into --out (under build/: never into a res/ folder).
"""
import argparse
import json
import os
import sys

try:
    from PIL import Image, ImageChops, ImageDraw
except ImportError:
    sys.exit("Needs Pillow: pip install pillow")


def load(path, top, bottom):
    img = Image.open(path).convert("RGB")
    if top or bottom:
        img = img.crop((0, top, img.width, img.height - bottom))
    return img


def regions(mask, width, height, cell):
    """Groups the differing pixels into boxes: grid squares with differences, joined when they touch."""
    cols, rows = (width + cell - 1) // cell, (height + cell - 1) // cell
    px = mask.load()
    hot = set()
    for r in range(rows):
        for c in range(cols):
            x0, y0 = c * cell, r * cell
            x1, y1 = min(x0 + cell, width), min(y0 + cell, height)
            count = sum(1 for y in range(y0, y1) for x in range(x0, x1) if px[x, y])
            # a few stray pixels in a square are anti-aliasing, not a difference
            if count >= max(2, (x1 - x0) * (y1 - y0) // 16):
                hot.add((c, r))
    boxes, seen = [], set()
    for start in hot:
        if start in seen:
            continue
        stack, cells = [start], []
        seen.add(start)
        while stack:
            c, r = stack.pop()
            cells.append((c, r))
            for n in ((c + 1, r), (c - 1, r), (c, r + 1), (c, r - 1)):
                if n in hot and n not in seen:
                    seen.add(n)
                    stack.append(n)
        x0 = min(c for c, _ in cells) * cell
        y0 = min(r for _, r in cells) * cell
        x1 = min((max(c for c, _ in cells) + 1) * cell, width)
        y1 = min((max(r for _, r in cells) + 1) * cell, height)
        boxes.append((x0, y0, x1, y1))
    return sorted(boxes, key=lambda b: (b[2] - b[0]) * (b[3] - b[1]), reverse=True)


def main():
    ap = argparse.ArgumentParser(description="Compare a Figma export with a device screenshot.")
    ap.add_argument("figma")
    ap.add_argument("device")
    ap.add_argument("--out", required=True)
    ap.add_argument("--density", type=int, default=0)
    ap.add_argument("--cut-top", type=int, default=0)
    ap.add_argument("--cut-bottom", type=int, default=0)
    ap.add_argument("--figma-cut-top", type=int, default=0)
    ap.add_argument("--figma-cut-bottom", type=int, default=0)
    ap.add_argument("--threshold", type=int, default=32)
    ap.add_argument("--cell", type=int, default=8)
    a = ap.parse_args()

    figma_raw = load(a.figma, a.figma_cut_top, a.figma_cut_bottom)
    device = load(a.device, a.cut_top, a.cut_bottom)
    scale = device.width / figma_raw.width
    figma = figma_raw.resize((device.width, round(figma_raw.height * scale)), Image.LANCZOS)
    height = min(figma.height, device.height)
    figma_c, device_c = figma.crop((0, 0, device.width, height)), device.crop((0, 0, device.width, height))

    os.makedirs(a.out, exist_ok=True)
    out = lambda name: os.path.join(a.out, name)

    side = Image.new("RGB", (device.width * 2 + 16, max(figma.height, device.height)), "white")
    side.paste(figma, (0, 0))
    side.paste(device, (device.width + 16, 0))
    side.save(out("side_by_side.png"))
    Image.blend(figma_c, device_c, 0.5).save(out("overlay.png"))

    delta = ImageChops.difference(figma_c, device_c).convert("L")
    mask = delta.point(lambda v: 255 if v > a.threshold else 0)
    dim = Image.blend(device_c, Image.new("RGB", device_c.size, "white"), 0.6)
    dim.paste(Image.new("RGB", device_c.size, (230, 0, 0)), (0, 0), mask)
    dim.save(out("diff.png"))

    found = regions(mask, device.width, height, a.cell)
    boxed = device_c.copy()
    draw = ImageDraw.Draw(boxed)
    for i, (x0, y0, x1, y1) in enumerate(found, 1):
        draw.rectangle((x0, y0, x1 - 1, y1 - 1), outline=(230, 0, 0), width=3)
        draw.text((x0 + 4, y0 + 2), str(i), fill=(230, 0, 0))
    boxed.save(out("boxes.png"))

    differing = mask.histogram()[255]
    to_dp = (lambda v: round(v * 160 / a.density, 1)) if a.density else None
    report = {
        "figma_px": list(Image.open(a.figma).size),
        "device_px": list(Image.open(a.device).size),
        "compared_px": [device.width, height],
        "scale": round(scale, 4),
        "height_gap_px": figma.height - device.height,
        "differing_percent": round(100 * differing / (device.width * height), 2),
        "threshold": a.threshold,
        "boxes": [
            {"n": i, "px": [x0, y0, x1 - x0, y1 - y0],
             **({"dp": [to_dp(x0), to_dp(y0), to_dp(x1 - x0), to_dp(y1 - y0)]} if to_dp else {})}
            for i, (x0, y0, x1, y1) in enumerate(found, 1)
        ],
    }
    with open(out("report.json"), "w") as f:
        json.dump(report, f, indent=2)

    print(f"scale {report['scale']}, {report['differing_percent']} % differs, {len(found)} areas, "
          f"height gap {report['height_gap_px']} px")
    for b in report["boxes"][:10]:
        print(f"  #{b['n']}: px {b['px']}" + (f"  dp {b['dp']}" if "dp" in b else ""))
    print(f"Written to {a.out}: side_by_side.png overlay.png diff.png boxes.png report.json")


if __name__ == "__main__":
    main()
