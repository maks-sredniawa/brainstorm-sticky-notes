#!/usr/bin/env python3
"""Draw the bolt Note's MARK and HOLE curves from polygons with rounded corners.

Prints both as path data to paste over `mark.py`'s MARK and HOLE. Edit the polygons, corner radii or
tilt below and re-run; `--preview <png>` renders the result on the icon's ground for a quick look.

    python3 art/draw-mark.py [--preview /tmp/mark.png]
"""

import argparse
import math

TILT_DEGREES = -7
NOTE = [(-50, -50), (50, -50), (50, 18), (18, 50), (-50, 50)]
NOTE_RADIUS = 9
BOLT = [(-1, -43), (25, -43), (11, -10), (28, -10), (-13, 46), (-5, 5), (-23, 5)]
BOLT_SHIFT_X = -2
BOLT_RADIUS = 3
KAPPA = 0.5523


def rotate(p):
    c, s = math.cos(math.radians(TILT_DEGREES)), math.sin(math.radians(TILT_DEGREES))
    return p[0] * c - p[1] * s, p[0] * s + p[1] * c


def signed_area(poly):
    return sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(poly, poly[1:] + poly[:1])) / 2


def lerp(a, b, t):
    return a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t


def clockwise(poly):
    return poly if signed_area(poly) > 0 else poly[::-1]


def rounded(poly, radius):
    """A polygon as cubic control points (start + 3 per segment), each corner rounded off."""
    corners = []
    for i, corner in enumerate(poly):
        before, after = poly[i - 1], poly[(i + 1) % len(poly)]
        entry = lerp(corner, before, min(radius / math.dist(before, corner), 0.45))
        exit_ = lerp(corner, after, min(radius / math.dist(corner, after), 0.45))
        corners.append((entry, corner, exit_))
    pts = [corners[0][2]]
    for i in range(1, len(poly) + 1):
        entry, corner, exit_ = corners[i % len(poly)]
        start = pts[-1]
        pts += [lerp(start, entry, 1 / 3), lerp(start, entry, 2 / 3), entry]
        pts += [lerp(entry, corner, KAPPA), lerp(exit_, corner, KAPPA), exit_]
    return pts


def path_data(pts):
    def f(p):
        return f"{p[0]:.2f},{p[1]:.2f}"

    segments = "".join("C" + " ".join(f(pts[i + j]) for j in range(3)) for i in range(1, len(pts), 3))
    return f"M{f(pts[0])}{segments}Z"


def draw():
    note = clockwise([rotate(p) for p in NOTE])
    bolt = clockwise([rotate((x + BOLT_SHIFT_X, y)) for x, y in BOLT])
    return path_data(rounded(note, NOTE_RADIUS)), path_data(rounded(bolt, BOLT_RADIUS))


def preview(path, shape, hole, size=432):
    from PIL import Image, ImageDraw

    import mark

    tf = mark.fit(size, size * 0.6, (mark.Subpath(shape),))
    img = Image.new("RGB", (size, size), mark.GROUND)
    d = ImageDraw.Draw(img)
    d.polygon(mark.outline(mark.Subpath(shape), tf), fill=mark.MARK_INK)
    d.polygon(mark.outline(mark.Subpath(hole), tf), fill=mark.GROUND)
    img.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--preview", metavar="PNG", help="also render the mark on its ground to this file")
    args = parser.parse_args()
    shape, hole = draw()
    print("MARK =", repr(shape))
    print("HOLE =", repr(hole))
    if args.preview:
        preview(args.preview, shape, hole)


if __name__ == "__main__":
    main()
