#!/usr/bin/env python3
"""Export the original Cloudbreath cloud brand mark to a 1024x1024 transparent PNG.

The path data here is the exact filled silhouette of
``CloudbreathIcons.CloudBrand`` in
``app/src/main/kotlin/io/github/boulea7/cloudbreath/ui/CloudIcons.kt``
(24x24 viewport, six cubic segments). Rasterising the same curves keeps the
store icon pipeline (``tools/make_icon.py``) and the in-app Compose mark on one
original brand shape instead of the vibelab-starter four-point sparkle.

The mark is centred inside the ~460-560 px safe area expected by
``make_icon.py`` (the R1001 glass plate spans roughly x 232..792 / y 322..702).
The output is written to ``store/source/icon-source-1024.png`` and is used
verbatim as ``icon_3d_layer_2.png`` (front mark).

Requirements: Pillow (same venv as make_icon.py / make_poster.py).
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

SIZE = 1024
SS = 4  # supersampling for smooth curves

# Brand cloud-blue ramp aligned with CloudbreathTokens.AccentSurface / AccentInk.
ACCENT = (74, 99, 232)        # #4A63E8
BODY_TOP = (124, 143, 245)    # lighter mist blue
BODY_BOTTOM = (61, 85, 214)   # #3D55D6 deep ink blue
SHEEN = (255, 255, 255)

# CloudBrand path in the 24x24 Compose viewport:
# moveTo(6.5,18.5) then six cubic curveTo(c1x,c1y,c2x,c2y,x,y) segments.
CLOUD_PATH: list[tuple[str, tuple[float, ...]]] = [
    ("M", (6.5, 18.5)),
    ("C", (3.9, 18.5, 2.0, 16.5, 2.0, 14.1)),
    ("C", (2.0, 11.9, 3.7, 10.1, 5.9, 9.8)),
    ("C", (6.6, 7.1, 8.9, 5.2, 11.7, 5.2)),
    ("C", (14.6, 5.2, 17.0, 7.4, 17.4, 10.2)),
    ("C", (19.6, 10.5, 21.5, 12.2, 21.5, 14.4)),
    ("C", (21.5, 16.7, 19.7, 18.5, 17.4, 18.5)),
    ("Z", ()),
]

# Target cloud width in final pixels (height follows the path aspect ~13.3/19.5).
TARGET_WIDTH = 520.0
VIEW_MIN_X, VIEW_MAX_X = 2.0, 21.5
VIEW_MIN_Y, VIEW_MAX_Y = 5.2, 18.5


def cubic_points(p0, p1, p2, p3, steps: int = 28):
    """Flatten one cubic Bezier into `steps` segments (excluding p0)."""
    pts = []
    for i in range(1, steps + 1):
        t = i / steps
        mt = 1.0 - t
        x = mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0]
        y = mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1]
        pts.append((x, y))
    return pts


def cloud_polygon(scale: float, offset_x: float, offset_y: float) -> list[tuple[float, float]]:
    """Map the viewport path to supersampled pixel coordinates."""
    polygon: list[tuple[float, float]] = []
    current = (0.0, 0.0)
    for op, args in CLOUD_PATH:
        if op == "M":
            current = (args[0], args[1])
            polygon.append((
                (current[0] * scale + offset_x) * SS,
                (current[1] * scale + offset_y) * SS,
            ))
        elif op == "C":
            c1 = (args[0], args[1])
            c2 = (args[2], args[3])
            end = (args[4], args[5])
            mapped = lambda p: (  # noqa: E731 - small local mapping
                (p[0] * scale + offset_x) * SS,
                (p[1] * scale + offset_y) * SS,
            )
            polygon.extend(cubic_points(mapped(current), mapped(c1), mapped(c2), mapped(end)))
            current = end
        elif op == "Z":
            break
    return polygon


def vertical_gradient(size: int, top: tuple[int, ...], bottom: tuple[int, ...]) -> Image.Image:
    """Vertical RGBA gradient; accepts RGB (opaque) or RGBA endpoint tuples."""
    column = Image.new("RGBA", (1, size))
    px = column.load()
    top_a = top[3] if len(top) > 3 else 255
    bottom_a = bottom[3] if len(bottom) > 3 else 255
    for y in range(size):
        t = y / max(1, size - 1)
        px[0, y] = (
            int(round(top[0] + (bottom[0] - top[0]) * t)),
            int(round(top[1] + (bottom[1] - top[1]) * t)),
            int(round(top[2] + (bottom[2] - top[2]) * t)),
            int(round(top_a + (bottom_a - top_a) * t)),
        )
    return column.resize((size, size), Image.Resampling.BILINEAR)


def render_cloud_source() -> Image.Image:
    big = SIZE * SS
    scale = TARGET_WIDTH / (VIEW_MAX_X - VIEW_MIN_X)
    view_center_x = (VIEW_MIN_X + VIEW_MAX_X) / 2.0
    view_center_y = (VIEW_MIN_Y + VIEW_MAX_Y) / 2.0
    # Centre the cloud bounds on the 1024 canvas centre (511.5).
    offset_x = SIZE / 2.0 - view_center_x * scale
    offset_y = SIZE / 2.0 - view_center_y * scale

    polygon = cloud_polygon(scale, offset_x, offset_y)

    mask_big = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask_big).polygon(polygon, fill=255)

    # Soft brand halo behind the mark (blurred mask, accent RGB everywhere).
    halo_mask = mask_big.filter(ImageFilter.GaussianBlur(26 * SS)).point(lambda v: int(v * 0.30))
    halo = Image.new("RGBA", (big, big), ACCENT + (0,))
    halo.putalpha(halo_mask)

    # Gradient body clipped to the cloud silhouette.
    body_grad = vertical_gradient(big, BODY_TOP, BODY_BOTTOM)
    body = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    body.paste(body_grad, (0, 0), mask_big)

    # Upper-left soft sheen clipped to the cloud.
    sheen_grad = vertical_gradient(big, (255, 255, 255, 110), (255, 255, 255, 0))
    sheen = Image.new("RGBA", (big, big), (255, 255, 255, 0))
    sheen.paste(sheen_grad, (0, 0), mask_big)
    body = Image.alpha_composite(body, sheen)

    mark = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    mark = Image.alpha_composite(mark, halo)
    mark = Image.alpha_composite(mark, body)
    return mark.resize((SIZE, SIZE), Image.Resampling.LANCZOS)


def main() -> int:
    root = Path(__file__).resolve().parent.parent
    out = root / "store" / "source" / "icon-source-1024.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    image = render_cloud_source()
    image.save(out, format="PNG", optimize=True)
    print(f"[ok] wrote Cloudbreath cloud source -> {out.relative_to(root)} "
          f"({out.stat().st_size // 1024} KiB, {image.size[0]}x{image.size[1]})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
