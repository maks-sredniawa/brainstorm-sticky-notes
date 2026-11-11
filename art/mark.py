"""Brainstorm's mark, the single definition of this app's identity: a tilted Note with a lightning bolt
punched through it. Both generators import it (`make-launcher-icon.py`
emits it as `VectorDrawable` path data, `make-feature-graphic.py` rasterises it with PIL), so
whatever you put here cannot drift into being two different marks.

The curves were drawn as polygons with rounded corners by `art/draw-mark.py`, not traced from an
image, so there is no concept image. To redraw it, edit the polygons there and paste what it prints
over MARK and HOLE below (`art/trace-mark.py <image>` does the same from an image); nothing else in
the pipeline changes.

**Use art you have the right to ship.** An icon traced from an emoji font, a stock icon or someone
else's mark is a licence obligation at best and a rejected Play upload at worst. Art you generated
from your own prompt, or drew, is clean.

The geometry is two subpaths: the shape, and the hole punched out of it. Coordinates are in
arbitrary units around an origin at the mark's centre; callers fit them to their own canvas with
`fit()`. y grows downward, as it does in both SVG and PIL.
"""

import re
from dataclasses import dataclass

# The icon's two colours — take both from the app's generated scheme (`scripts/gen_scheme.py`) rather
# than picking them for the icon, so the identity and the app agree. They are the *only* copy:
# make-launcher-icon.py writes ic_launcher_background.xml from GROUND, so recolouring the identity is
# an edit here and a re-run, never a second value somewhere else to keep in step. (It used to be
# two — this file and a hand-written background drawable — and an app built from the template found
# them disagreeing the first time its palette moved.)
#
# The ground is a cool `primary` under a warm `tertiaryContainer` ink. Indigo stays indigo at dark
# tones; a dark tone of a warm hue is brown, which is why a warm hue is never the ground (the first app
# built from this template tried one, then a gradient whose middle was the same mud at 44dp). Judge
# the ground at launcher size on a real home screen, light and dark.
GROUND = (0x44, 0x50, 0xCA)  # the light scheme's `primary`
MARK_INK = (0xFF, 0xDF, 0x98)  # the light scheme's `tertiaryContainer`


@dataclass(frozen=True)
class Subpath:
    """One closed contour, as cubic path data.

    `d` is always wound CLOCKWISE on screen (positive shoelace area with y downward). A hole is
    stored the same way and reversed at read time by `nodes()`, so it is subtracted by the non-zero
    fill rule that both SVG and VectorDrawable use by default. That is what makes the hole a real
    hole rather than a shape painted in the background colour — and it is why it survives the
    monochrome layer, where Android tints everything one flat colour and a painted hole would vanish.
    """

    d: str
    hole: bool = False


# A Note tilted 7° with its bottom-right corner peeled off.
MARK = (
    "M-46.79,-44.63"
        "C-19.66,-47.96 7.47,-51.29 34.60,-54.62"
        "C39.53,-55.23 44.02,-51.72 44.63,-46.79"
        "C46.66,-30.25 48.69,-13.70 50.72,2.84"
        "C51.33,7.77 49.34,14.95 46.28,18.86"
        "C40.69,26.02 35.09,33.18 29.50,40.34"
        "C26.44,44.26 19.96,47.92 15.03,48.53"
        "C-1.52,50.56 -18.06,52.59 -34.60,54.62"
        "C-39.53,55.23 -44.02,51.72 -44.63,46.79"
        "C-47.96,19.66 -51.29,-7.47 -54.62,-34.60"
        "C-55.23,-39.53 -51.72,-44.02 -46.79,-44.63"
        "Z"
)

# A lightning bolt punched through it: the storm in Brainstorm.
HOLE = (
    "M-5.24,-42.68"
        "C1.38,-43.49 7.99,-44.30 14.61,-45.12"
        "C16.26,-45.32 17.22,-44.19 16.76,-42.60"
        "C14.02,-33.03 11.28,-23.47 8.54,-13.91"
        "C8.08,-12.31 9.05,-11.19 10.69,-11.39"
        "C14.33,-11.83 17.97,-12.28 21.61,-12.73"
        "C23.25,-12.93 23.93,-11.92 23.12,-10.48"
        "C12.81,7.97 2.50,26.42 -7.82,44.87"
        "C-8.63,46.31 -9.19,46.15 -9.07,44.49"
        "C-8.23,32.60 -7.39,20.70 -6.55,8.81"
        "C-6.43,7.16 -7.67,5.98 -9.32,6.18"
        "C-13.29,6.67 -17.26,7.16 -21.23,7.64"
        "C-22.87,7.85 -23.80,6.73 -23.30,5.15"
        "C-18.57,-9.72 -13.85,-24.59 -9.13,-39.45"
        "C-8.62,-41.03 -6.88,-42.48 -5.24,-42.68"
        "Z"
)

PARTS = (
    Subpath(MARK),
    Subpath(HOLE, hole=True),
)

_NUM = re.compile(r"-?\d*\.?\d+(?:e-?\d+)?")


def _points(d):
    """Path data -> the flat control-point list: 1 start point plus 3 per cubic segment."""
    pts = []
    for chunk in re.finditer(r"[MC]([^MCZz]*)", d):
        nums = [float(v) for v in _NUM.findall(chunk.group(1))]
        pts += list(zip(nums[0::2], nums[1::2]))
    return pts


def nodes(e, tf=lambda p: p):
    """Control points, caller-transformed, wound for fill or hole."""
    pts = _points(e.d)
    if e.hole:
        pts.reverse()
    return [tf(p) for p in pts]


def path_data(e, tf=lambda p: p, precision=2):
    """SVG/VectorDrawable path data for one subpath."""
    n = nodes(e, tf)

    def f(p):
        return f"{round(p[0], precision):g},{round(p[1], precision):g}"

    out = [f"M{f(n[0])}"]
    for i in range(1, len(n), 3):
        out.append("C" + " ".join(f(n[i + j]) for j in range(3)))
    return "".join(out) + "Z"


def outline(e, tf=lambda p: p, steps=32):
    """The same subpath flattened to a polygon, for renderers that can't draw curves."""
    n = nodes(e, tf)
    pts = []
    for i in range(1, len(n), 3):
        (x0, y0), (x1, y1), (x2, y2), (x3, y3) = n[i - 1], n[i], n[i + 1], n[i + 2]
        for s in range(steps):
            t = s / steps
            u = 1 - t
            pts.append((
                u * u * u * x0 + 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t * x3,
                u * u * u * y0 + 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t * y3,
            ))
    return pts


def bounds(parts=PARTS):
    """Bounding box of the silhouette. Holes are ignored — a hole cannot extend the mark."""
    xs, ys = [], []
    for e in parts:
        if e.hole:
            continue
        for x, y in outline(e):
            xs.append(x)
            ys.append(y)
    return min(xs), min(ys), max(xs), max(ys)


def fit(canvas, art_size, parts=PARTS):
    """A transform placing the mark centred on a square canvas at a given longest-side size.

    Returns a function mapping mark coordinates to canvas coordinates.
    """
    x0, y0, x1, y1 = bounds(parts)
    scale = art_size / max(x1 - x0, y1 - y0)
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    return lambda p: (canvas / 2 + (p[0] - cx) * scale, canvas / 2 + (p[1] - cy) * scale)
