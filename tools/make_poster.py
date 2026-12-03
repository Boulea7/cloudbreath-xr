#!/usr/bin/env python3
"""Cloudbreath store-material pipeline.

Produces the PICO Vibe Lab / Space Program marketing images from a screenshot and
the bundled SIL-OFL Noto Sans SC font (no network, no Node):

  store/poster-2560x1440.jpg        required wide poster, exact 2560x1440 JPG <= 5 MiB
  store/detail-1.jpg                required detail image, exact 2560x1440 JPG <= 5 MiB
  store/square-poster-1024.jpg      Space Program square poster, 1024x1024 JPG <= 5 MiB

Pass a real headset screenshot with --screenshot (any size; it is cover-fitted into
the glass frame). Without --screenshot the script renders a clean Cloudbreath mock
of the breathing stage (rhythm cards, duration segments, soundscape picker and
the glowing cloud) plus the independent check-in journal calendar window, using
the same cloud silhouette as ``tools/make_cloud_source.py`` /
``CloudbreathIcons.CloudBrand``. The mock is brand-correct artwork; replace
detail-1.jpg with real headset captures before final submission.

Requirements: Pillow. Install into a virtualenv (recommended on Homebrew/uv
Python, which is PEP 668 externally managed):
``python3 -m venv .venv && .venv/bin/pip install pillow`` then run with
``.venv/bin/python tools/make_poster.py``; or ``python3 -m pip install --user pillow``
on a Python that allows user installs.

Examples:
  python3 tools/make_poster.py
  python3 tools/make_poster.py --screenshot store/source/cloudbreath-stage.png \
      --title "云息" --title-en "Cloudbreath" \
      --subtitle "三种呼吸节律 · CC0 音景混音 · 打卡日历，完全离线"
"""

from __future__ import annotations

import argparse
import io
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageFont
except ImportError:  # pragma: no cover
    sys.stderr.write(
        "ERROR: Pillow is required by tools/make_poster.py.\n"
        "Recommended (works on Homebrew/uv/PEP 668 Python):\n"
        "  python3 -m venv .venv && .venv/bin/pip install pillow\n"
        "  .venv/bin/python tools/make_poster.py\n"
        "Or with uv:  uv venv && uv pip install pillow && uv run python tools/make_poster.py\n"
        "On a non-externally-managed Python you may also use:  python3 -m pip install --user pillow\n"
    )
    raise SystemExit(2)

W, H = 2560, 1440
SQUARE = 1024
MAX_JPG_BYTES = 5 * 1024 * 1024

INK = (31, 36, 48)
INK_SECONDARY = (74, 81, 96)
INK_MUTED = (102, 112, 127)
ACCENT = (46, 91, 255)
ACCENT_DEEP = (31, 71, 214)
WHITE = (255, 255, 255)
BG_TOP = (255, 255, 255)
BG_BOTTOM = (233, 240, 255)
GLASS = (255, 255, 255)


# --------------------------------------------------------------------------- #
# Fonts and text
# --------------------------------------------------------------------------- #

def load_font(size: int, weight: int = 700, font_path: Path | None = None) -> ImageFont.FreeTypeFont:
    candidates = []
    if font_path is not None:
        candidates.append(font_path)
    root = Path(__file__).resolve().parent.parent
    candidates.append(root / "tools/fonts/NotoSansSC-VF.ttf")
    candidates.extend(
        [
            Path("/System/Library/Fonts/PingFang.ttc"),
            Path("/System/Library/Fonts/Hiragino Sans GB.ttc"),
            Path("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"),
            Path("/usr/share/fonts/truetype/noto/NotoSansSC-Regular.ttf"),
        ]
    )
    for path in candidates:
        try:
            font = ImageFont.truetype(str(path), size)
            try:
                font.set_variation_by_axes([weight])
            except Exception:
                try:
                    font.set_variation_by_name("Bold" if weight >= 600 else "Regular")
                except Exception:
                    pass
            return font
        except Exception:
            continue
    return ImageFont.load_default()


def text_width(draw: ImageDraw.ImageDraw, text: str, font: ImageFont.ImageFont) -> float:
    box = draw.textbbox((0, 0), text, font=font)
    return box[2] - box[0]


def _tokenize(text: str) -> list[tuple[str, str]]:
    """Split text into CJK characters, Latin words, whitespace and newlines."""
    tokens: list[tuple[str, str]] = []
    i = 0
    while i < len(text):
        ch = text[i]
        if ch == "\n":
            tokens.append(("nl", ch))
            i += 1
        elif ch.isspace():
            j = i
            while j < len(text) and text[j].isspace():
                j += 1
            tokens.append(("space", text[i:j]))
            i = j
        elif ord(ch) > 0x2E7F:  # CJK ideographs and full-width punctuation
            tokens.append(("cjk", ch))
            i += 1
        else:
            j = i
            while j < len(text) and not text[j].isspace() and ord(text[j]) <= 0x2E7F:
                j += 1
            tokens.append(("word", text[i:j]))
            i = j
    return tokens


def wrap_cjk(draw: ImageDraw.ImageDraw, text: str, font: ImageFont.ImageFont, max_width: int) -> list[str]:
    """Greedy wrap that breaks CJK per character but keeps Latin words intact."""
    lines: list[str] = []
    current = ""
    for kind, token in _tokenize(text):
        if kind == "nl":
            lines.append(current.rstrip())
            current = ""
            continue
        if kind == "space":
            if current and not current.endswith(" "):
                current += " "
            continue
        candidate = current + token
        if text_width(draw, candidate, font) <= max_width or not current.strip():
            current = candidate
        else:
            lines.append(current.rstrip())
            current = token
    if current.strip():
        lines.append(current.rstrip())
    return lines


def draw_text_block(
    draw: ImageDraw.ImageDraw,
    text: str,
    xy: tuple[int, int],
    font: ImageFont.ImageFont,
    fill: tuple[int, int, int],
    max_width: int | None = None,
    line_gap: int = 12,
) -> int:
    x, y = xy
    if max_width is None:
        draw.text((x, y), text, font=font, fill=fill)
        return y + font.size
    lines = wrap_cjk(draw, text, font, max_width)
    for line in lines:
        draw.text((x, y), line, font=font, fill=fill)
        y += font.size + line_gap
    return y - line_gap


def rounded_pill(
    draw: ImageDraw.ImageDraw,
    xy: tuple[int, int, int, int],
    fill: tuple[int, int, int, int] | None,
    outline: tuple[int, int, int, int] | None = None,
    width: int = 2,
    radius: int | None = None,
) -> None:
    x0, y0, x1, y1 = xy
    r = radius if radius is not None else (y1 - y0) // 2
    draw.rounded_rectangle(xy, radius=r, fill=fill, outline=outline, width=width)


# --------------------------------------------------------------------------- #
# Backgrounds and frames
# --------------------------------------------------------------------------- #

def gradient_bg(size: tuple[int, int], top=BG_TOP, bottom=BG_BOTTOM) -> Image.Image:
    w, h = size
    column = Image.new("RGB", (1, h))
    px = column.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))  # type: ignore
    return column.resize((w, h), Image.Resampling.BILINEAR)


def add_glows(canvas: Image.Image) -> None:
    w, h = canvas.size
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((-w * 0.18, -h * 0.28, w * 0.5, h * 0.55), fill=ACCENT + (38,))
    d.ellipse((w * 0.62, h * 0.55, w * 1.2, h * 1.25), fill=(124, 108, 255, 40))
    d.ellipse((w * 0.35, -h * 0.2, w * 0.9, h * 0.35), fill=(120, 190, 255, 30))
    layer = layer.filter(ImageFilter.GaussianBlur(120))
    canvas.alpha_composite(layer)


def decorative_rings(canvas: Image.Image, box: tuple[int, int, int, int]) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    for r, alpha, width in ((760, 26, 6), (620, 34, 4), (480, 22, 3)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=ACCENT + (alpha,), width=width)
    canvas.alpha_composite(layer)


def cover_fit(image: Image.Image, box_w: int, box_h: int) -> Image.Image:
    """Scale image to cover box, center-crop to exact box size."""
    src_w, src_h = image.size
    scale = max(box_w / src_w, box_h / src_h)
    new_w, new_h = max(1, round(src_w * scale)), max(1, round(src_h * scale))
    resized = image.resize((new_w, new_h), Image.Resampling.LANCZOS)
    left = (new_w - box_w) // 2
    top = (new_h - box_h) // 2
    return resized.crop((left, top, left + box_w, top + box_h))


def rounded_frame(
    canvas: Image.Image,
    content: Image.Image,
    box: tuple[int, int, int, int],
    radius: int,
    shadow: bool = True,
    border: bool = True,
) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    if shadow:
        shadow_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        sd = ImageDraw.Draw(shadow_layer)
        sd.rounded_rectangle((x0, y0 + 26, x1, y1 + 26), radius=radius, fill=(31, 36, 48, 90))
        shadow_layer = shadow_layer.filter(ImageFilter.GaussianBlur(34))
        canvas.alpha_composite(shadow_layer)
    mask = Image.new("L", (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w, h), radius=radius, fill=255)
    fitted = cover_fit(content.convert("RGBA"), w, h)
    canvas.paste(fitted, (x0, y0), mask)
    if border:
        bd = ImageDraw.Draw(canvas)
        bd.rounded_rectangle(box, radius=radius, outline=(255, 255, 255, 230), width=4)
        bd.rounded_rectangle(
            (x0 + 3, y0 + 3, x1 - 3, y1 - 3), radius=radius - 3, outline=ACCENT + (60,), width=2
        )


# --------------------------------------------------------------------------- #
# Built-in Cloudbreath mock: breathing stage + config panel + journal calendar
# --------------------------------------------------------------------------- #

# CloudBrand silhouette in the 24x24 Compose viewport (mirrors
# tools/make_cloud_source.py / CloudbreathIcons.CloudBrand).
_CLOUD_PATH: list[tuple[str, tuple[float, ...]]] = [
    ("M", (6.5, 18.5)),
    ("C", (3.9, 18.5, 2.0, 16.5, 2.0, 14.1)),
    ("C", (2.0, 11.9, 3.7, 10.1, 5.9, 9.8)),
    ("C", (6.6, 7.1, 8.9, 5.2, 11.7, 5.2)),
    ("C", (14.6, 5.2, 17.0, 7.4, 17.4, 10.2)),
    ("C", (19.6, 10.5, 21.5, 12.2, 21.5, 14.4)),
    ("C", (21.5, 16.7, 19.7, 18.5, 17.4, 18.5)),
    ("Z", ()),
]


def _cloud_polygon(cx: float, cy: float, width: float, steps: int = 24) -> list[tuple[float, float]]:
    """Flatten the CloudBrand path into a pixel polygon centred at (cx, cy)."""
    scale = width / (21.5 - 2.0)
    off_x = cx - (2.0 + 21.5) / 2.0 * scale
    off_y = cy - (5.2 + 18.5) / 2.0 * scale
    polygon: list[tuple[float, float]] = []
    current = (0.0, 0.0)
    for op, args in _CLOUD_PATH:
        if op == "M":
            current = (args[0], args[1])
            polygon.append((current[0] * scale + off_x, current[1] * scale + off_y))
        elif op == "C":
            c1 = (args[0], args[1])
            c2 = (args[2], args[3])
            end = (args[4], args[5])
            p0 = current
            for i in range(1, steps + 1):
                t = i / steps
                mt = 1.0 - t
                x = mt**3 * p0[0] + 3 * mt**2 * t * c1[0] + 3 * mt * t**2 * c2[0] + t**3 * end[0]
                y = mt**3 * p0[1] + 3 * mt**2 * t * c1[1] + 3 * mt * t**2 * c2[1] + t**3 * end[1]
                polygon.append((x * scale + off_x, y * scale + off_y))
            current = end
    return polygon


def draw_cloud_mark(
    draw: ImageDraw.ImageDraw,
    cx: float,
    cy: float,
    width: float,
    fill: tuple[int, int, int, int],
    outline: tuple[int, int, int, int] | None = None,
    outline_width: int = 2,
) -> None:
    polygon = _cloud_polygon(cx, cy, width)
    draw.polygon(polygon, fill=fill)
    if outline is not None:
        draw.line(polygon + [polygon[0]], fill=outline, width=outline_width, joint="curve")


def render_mock_screenshot(w: int, h: int, font_path: Path | None = None) -> Image.Image:
    """Clean Cloudbreath mock: main breathing stage/config + journal calendar window."""
    img = gradient_bg((w, h), (252, 253, 255), (236, 243, 255)).convert("RGBA")
    d = ImageDraw.Draw(img)
    s = h / 900.0  # proportional scale against the reference 900 px height

    def f(size: int, weight: int = 700) -> ImageFont.FreeTypeFont:
        return load_font(max(12, int(size * s)), weight, font_path)

    def sp(v: float) -> int:
        return max(1, int(round(v * s)))

    p = sp(42)

    def card(box: tuple[int, int, int, int], radius: int, fill=(255, 255, 255, 252),
             outline=(214, 226, 250, 255), width: int = 2) -> None:
        sh = Image.new("RGBA", img.size, (0, 0, 0, 0))
        sd = ImageDraw.Draw(sh)
        sd.rounded_rectangle(
            (box[0], box[1] + sp(18), box[2], box[3] + sp(18)),
            radius=radius, fill=(31, 36, 48, 70),
        )
        sh = sh.filter(ImageFilter.GaussianBlur(sp(22)))
        img.alpha_composite(sh)
        d.rounded_rectangle(box, radius=radius, fill=fill,
                            outline=outline, width=max(1, sp(width)))

    def centered_text(text: str, cx: float, y: float, font, fill) -> None:
        tw = text_width(d, text, font)
        d.text((cx - tw / 2, y), text=text, font=font, fill=fill)

    def pill_text(box: tuple[int, int, int, int], text: str, font, fill, text_fill) -> None:
        rounded_pill(d, box, fill=fill, radius=(box[3] - box[1]) // 2)
        tw = text_width(d, text, font)
        th = font.size
        d.text(((box[0] + box[2] - tw) / 2, (box[1] + box[3] - th) / 2 - sp(2)),
               text=text, font=font, fill=text_fill)

    # ---- Main window (left, ~62.5% width): config + breathing stage -------
    main_box = (p, p, int(w * 0.625), h - p)
    mx0, my0, mx1, my1 = main_box
    card(main_box, sp(34))

    # Top bar: cloud brand + wordmark + three action pills.
    top_y = my0 + sp(40)
    draw_cloud_mark(d, mx0 + sp(58), top_y + sp(16), sp(46), ACCENT + (255,))
    d.text((mx0 + sp(104), top_y - sp(16)), "云息 Cloudbreath", font=f(27, 700), fill=INK)
    top_actions = ["设置", "EN", "打卡日历"]
    ax = mx1 - sp(34)
    for label in top_actions:
        af = f(18, 600)
        aw = int(text_width(d, label, af)) + sp(36)
        ah = sp(44)
        box = (ax - aw, top_y - sp(4), ax, top_y - sp(4) + ah)
        rounded_pill(d, box, fill=(255, 255, 255, 245), outline=(214, 226, 250, 255),
                     width=max(1, sp(2)), radius=ah // 2)
        d.text((box[0] + sp(18), box[1] + sp(8)), label, font=af, fill=INK)
        ax = box[0] - sp(12)

    inner_x = mx0 + sp(40)
    inner_right = mx1 - sp(40)
    content_top = my0 + sp(118)
    cfg_w = int((inner_right - inner_x) * 0.40)
    stage_x0 = inner_x + cfg_w + sp(28)
    stage_cx = (stage_x0 + inner_right) / 2

    # Config column: rhythm cards.
    y = content_top
    d.text((inner_x, y), "节律", font=f(20, 700), fill=INK)
    y += sp(34)
    modes = [
        ("4-7-8 呼吸", "吸 4 · 屏 7 · 呼 8", True),
        ("方块呼吸", "吸屏呼屏 4-4-4-4", False),
        ("共振呼吸", "约每分钟 5.5 次", False),
    ]
    card_h = sp(64)
    for name, sub, selected in modes:
        box = (inner_x, y, inner_x + cfg_w, y + card_h)
        if selected:
            d.rounded_rectangle(box, radius=sp(16), fill=ACCENT + (255,),
                                outline=ACCENT_DEEP + (255,), width=max(1, sp(2)))
            name_color = WHITE
            sub_color = (226, 233, 255)
        else:
            d.rounded_rectangle(box, radius=sp(16), fill=(255, 255, 255, 252),
                                outline=(214, 226, 250, 255), width=max(1, sp(2)))
            name_color = INK
            sub_color = INK_MUTED
        d.text((inner_x + sp(18), y + sp(9)), name, font=f(20, 700), fill=name_color)
        d.text((inner_x + sp(18), y + sp(37)), sub, font=f(14, 400), fill=sub_color)
        if selected:
            ccx, ccy, cr = inner_x + cfg_w - sp(32), y + card_h / 2, sp(13)
            d.ellipse((ccx - cr, ccy - cr, ccx + cr, ccy + cr), fill=WHITE)
            d.line((ccx - cr * 0.45, ccy, ccx - cr * 0.1, ccy + cr * 0.4),
                   fill=ACCENT, width=max(2, sp(3)))
            d.line((ccx - cr * 0.1, ccy + cr * 0.4, ccx + cr * 0.5, ccy - cr * 0.4),
                   fill=ACCENT, width=max(2, sp(3)))
        y += card_h + sp(12)

    y += sp(8)
    d.text((inner_x, y), "时长", font=f(20, 700), fill=INK)
    y += sp(34)
    chip_h = sp(48)
    durations = ["3 分钟", "5 分钟", "10 分钟"]
    chip_gap = sp(8)
    chip_w = (cfg_w - 2 * chip_gap) // 3
    for i, label in enumerate(durations):
        bx0 = inner_x + i * (chip_w + chip_gap)
        box = (bx0, y, bx0 + chip_w, y + chip_h)
        selected = i == 1
        rounded_pill(d, box, fill=ACCENT + (255,) if selected else (255, 255, 255, 252),
                     outline=ACCENT_DEEP + (255,) if selected else (214, 226, 250, 255),
                     width=max(1, sp(2)), radius=chip_h // 2)
        pill_text(box, label, f(16, 700), None, WHITE if selected else INK)
    y += chip_h + sp(18)

    d.text((inner_x, y), "音景", font=f(20, 700), fill=INK)
    y += sp(34)
    seg_h = sp(44)
    segments = ["无", "雨", "鸟鸣", "风"]
    seg_gap = sp(6)
    seg_w = (cfg_w - 3 * seg_gap) // 4
    for i, label in enumerate(segments):
        bx0 = inner_x + i * (seg_w + seg_gap)
        box = (bx0, y, bx0 + seg_w, y + seg_h)
        selected = i == 1
        rounded_pill(d, box, fill=ACCENT + (255,) if selected else (255, 255, 255, 252),
                     outline=ACCENT_DEEP + (255,) if selected else (214, 226, 250, 255),
                     width=max(1, sp(2)), radius=seg_h // 2)
        pill_text(box, label, f(15, 700), None, WHITE if selected else INK)
    y += seg_h + sp(12)

    d.text((inner_x, y), "雨音量", font=f(16, 600), fill=INK_SECONDARY)
    pct = "40%"
    d.text((inner_x + cfg_w - text_width(d, pct, f(16, 700)), y), pct,
           font=f(16, 700), fill=INK_MUTED)
    y += sp(28)
    track_h = sp(8)
    d.rounded_rectangle((inner_x, y, inner_x + cfg_w, y + track_h),
                        radius=track_h // 2, fill=(222, 230, 246, 255))
    d.rounded_rectangle((inner_x, y, inner_x + int(cfg_w * 0.4), y + track_h),
                        radius=track_h // 2, fill=ACCENT + (255,))
    thumb_r = sp(13)
    tx = inner_x + int(cfg_w * 0.4)
    d.ellipse((tx - thumb_r, y + track_h / 2 - thumb_r, tx + thumb_r, y + track_h / 2 + thumb_r),
              fill=WHITE, outline=ACCENT, width=max(2, sp(3)))
    y += sp(34)

    # Cue toggle row.
    d.text((inner_x, y + sp(4)), "相位提示音", font=f(16, 400), fill=INK_SECONDARY)
    sw_w, sw_h = sp(56), sp(30)
    sw_box = (inner_x + cfg_w - sw_w, y, inner_x + cfg_w, y + sw_h)
    rounded_pill(d, sw_box, fill=ACCENT + (255,), radius=sw_h // 2)
    knob_r = sw_h // 2 - sp(3)
    kx = sw_box[2] - sw_h // 2
    d.ellipse((kx - knob_r, sw_box[1] + sw_h / 2 - knob_r,
               kx + knob_r, sw_box[1] + sw_h / 2 + knob_r), fill=WHITE)

    # Stage area: glowing hero cloud + phase + CTA.
    cloud_w = min(int((inner_right - stage_x0) * 0.66), sp(300))
    cloud_cy = content_top + sp(150)
    glow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gr = cloud_w * 0.72
    gd.ellipse((stage_cx - gr, cloud_cy - gr * 0.8, stage_cx + gr, cloud_cy + gr * 0.8),
               fill=ACCENT + (46,))
    glow = glow.filter(ImageFilter.GaussianBlur(sp(46)))
    img.alpha_composite(glow)
    draw_cloud_mark(d, stage_cx, cloud_cy, cloud_w, (255, 255, 255, 255),
                    outline=(214, 226, 250, 255), outline_width=max(2, sp(3)))

    phase_y = cloud_cy + cloud_w * 0.42
    phase_font = f(52, 700)
    count_font = f(68, 700)
    phase_text = "吸气"
    count_text = "4"
    pw = text_width(d, phase_text, phase_font)
    cw = text_width(d, count_text, count_font)
    gap = sp(18)
    total_w = pw + gap + cw
    px0 = stage_cx - total_w / 2
    d.text((px0, phase_y), phase_text, font=phase_font, fill=INK)
    d.text((px0 + pw + gap, phase_y - sp(10)), count_text, font=count_font, fill=ACCENT)

    centered_text("注视云团，捏合开始", stage_cx, phase_y + sp(92), f(22, 400), INK_SECONDARY)

    cta_font = f(28, 700)
    cta_text = "开始"
    cta_w = int(text_width(d, cta_text, cta_font)) + sp(110)
    cta_h = sp(76)
    cta_box = (int(stage_cx - cta_w / 2), my1 - sp(96), int(stage_cx + cta_w / 2), my1 - sp(96) + cta_h)
    rounded_pill(d, cta_box, fill=ACCENT + (255,), radius=cta_h // 2)
    # Play triangle + label.
    tri_cx = cta_box[0] + sp(44)
    tri_cy = (cta_box[1] + cta_box[3]) / 2
    tr = sp(13)
    d.polygon([(tri_cx - tr * 0.6, tri_cy - tr), (tri_cx - tr * 0.6, tri_cy + tr),
               (tri_cx + tr, tri_cy)], fill=WHITE)
    d.text((cta_box[0] + sp(72), cta_box[1] + sp(18)), cta_text, font=cta_font, fill=WHITE)

    # ---- Second window (right): check-in journal calendar ------------------
    jbox = (int(w * 0.665), p + sp(48), w - p, h - p - sp(48))
    jx0, jy0, jx1, jy1 = jbox
    card(jbox, sp(30), outline=ACCENT + (130,), width=3)
    jx = jx0 + sp(34)
    jxr = jx1 - sp(34)
    jy = jy0 + sp(34)

    # Header: calendar glyph + title + close pill.
    gy = jy + sp(4)
    d.rounded_rectangle((jx, gy, jx + sp(34), gy + sp(34)), radius=sp(8),
                        outline=ACCENT, width=max(2, sp(3)))
    d.line((jx + sp(9), gy, jx + sp(9), gy - sp(7)), fill=ACCENT, width=max(2, sp(3)))
    d.line((jx + sp(25), gy, jx + sp(25), gy - sp(7)), fill=ACCENT, width=max(2, sp(3)))
    d.text((jx + sp(50), jy - sp(4)), "打卡日历", font=f(32, 700), fill=INK)
    close_font = f(20, 700)
    close_text = "关闭"
    close_w = int(text_width(d, close_text, close_font)) + sp(44)
    close_h = sp(46)
    close_box = (jxr - close_w, jy, jxr, jy + close_h)
    rounded_pill(d, close_box, fill=ACCENT + (255,), radius=close_h // 2)
    d.text((close_box[0] + sp(22), close_box[1] + sp(9)), close_text, font=close_font, fill=WHITE)
    jy += sp(62)

    # Four headline metrics.
    metrics = [("7", "连续天数"), ("42", "累计分钟"), ("9", "练习次数"), ("5", "本月打卡")]
    tile_gap = sp(10)
    tile_w = (jxr - jx - 3 * tile_gap) // 4
    tile_h = sp(92)
    for i, (value, label) in enumerate(metrics):
        tx0 = jx + i * (tile_w + tile_gap)
        box = (tx0, jy, tx0 + tile_w, jy + tile_h)
        d.rounded_rectangle(box, radius=sp(16), fill=(255, 255, 255, 235),
                            outline=(214, 226, 250, 255), width=max(1, sp(2)))
        vf = f(32, 700)
        centered_text(value, tx0 + tile_w / 2, jy + sp(12), vf, ACCENT)
        lf = f(14, 400)
        centered_text(label, tx0 + tile_w / 2, jy + sp(56), lf, INK_MUTED)
    jy += tile_h + sp(16)

    # Month navigation.
    nav_h = sp(44)
    arrow_box = (jx, jy, jx + nav_h, jy + nav_h)
    rounded_pill(d, arrow_box, fill=(241, 237, 227, 255), radius=sp(12))
    d.text((jx + sp(14), jy + sp(6)), "‹", font=f(30, 700), fill=INK)
    month_text = "2026 年 12 月"
    centered_text(month_text, (jx + jxr) / 2, jy + sp(6), f(24, 700), INK)
    arrow_box_r = (jxr - nav_h, jy, jxr, jy + nav_h)
    rounded_pill(d, arrow_box_r, fill=(241, 237, 227, 255), radius=sp(12))
    d.text((jxr - nav_h + sp(15), jy + sp(6)), "›", font=f(30, 700), fill=INK)
    jy += nav_h + sp(14)

    # Weekday header.
    headers = ["一", "二", "三", "四", "五", "六", "日"]
    col_w = (jxr - jx) / 7
    for i, header in enumerate(headers):
        centered_text(header, jx + col_w * (i + 0.5), jy, f(16, 600), INK_MUTED)
    jy += sp(28)

    # 6x7 grid with the Cloudbreath five-tier opaque ramp + checks.
    tier_colors = {
        1: (0xE4, 0xE6, 0xF6, 255),
        2: (0xD2, 0xD6, 0xF4, 255),
        3: (0xB7, 0xBF, 0xF2, 255),
        4: (0x92, 0xA1, 0xEE, 255),
    }
    day_tier = {
        2: 2, 3: 3, 4: 4, 5: 1, 7: 2, 8: 3, 10: 4, 11: 2, 12: 3, 14: 1,
        15: 3, 17: 4, 18: 2, 21: 3, 22: 2, 24: 4, 25: 2, 28: 3, 29: 1, 30: 3,
    }
    checked_days = set(day_tier)
    today_day = 4
    import datetime as _dt
    first_weekday = _dt.date(2026, 12, 1).weekday()  # Monday=0
    cell_h = sp(42)
    grid_top = jy
    for index in range(42):
        day_num = index - first_weekday + 1
        row, col = divmod(index, 7)
        cx0 = jx + col * col_w + sp(2)
        cy0 = grid_top + row * cell_h + sp(2)
        cw = col_w - sp(4)
        ch = cell_h - sp(4)
        box = (cx0, cy0, cx0 + cw, cy0 + ch)
        in_month = 1 <= day_num <= 31
        if in_month:
            tier = day_tier.get(day_num, 0)
            if tier > 0:
                d.rounded_rectangle(box, radius=sp(10), fill=tier_colors[tier])
            if day_num == today_day:
                d.rounded_rectangle(box, radius=sp(10), outline=ACCENT, width=max(2, sp(2)))
            num_font = f(15, 700 if day_num == today_day else 400)
            num_color = INK
            centered_text(str(day_num), cx0 + cw / 2, cy0 + sp(2), num_font, num_color)
            if day_num in checked_days:
                ck_cx = cx0 + cw / 2
                ck_cy = cy0 + ch - sp(11)
                d.line((ck_cx - sp(5), ck_cy, ck_cx - sp(1), ck_cy + sp(4)),
                       fill=INK, width=max(2, sp(2)))
                d.line((ck_cx - sp(1), ck_cy + sp(4), ck_cx + sp(6), ck_cy - sp(5)),
                       fill=INK, width=max(2, sp(2)))
    grid_bottom = grid_top + 6 * cell_h

    # Recent records (only when the window is tall enough; the wide detail frame
    # has room, the smaller poster frame keeps the calendar as the focus).
    recent_y = grid_bottom + sp(16)
    row_h = sp(50)
    if recent_y + sp(30) + 2 * (row_h + sp(8)) < jy1 - sp(10):
        d.text((jx, recent_y), "最近记录", font=f(22, 700), fill=INK)
        recent_y += sp(34)
        records = [
            ("12月4日", "共振呼吸 · 10 分钟", "自然完成", (227, 242, 232, 255), (47, 107, 69, 255)),
            # AccentSoft (12% #4A63E8 over milk white) pre-blended to opaque,
            # because the final JPEG conversion drops the alpha channel.
            ("12月3日", "方块呼吸 · 5 分钟", "提前结束", (233, 236, 252, 255), ACCENT_DEEP + (255,)),
        ]
        for date_label, mode_label, tag, tag_fill, tag_ink in records:
            box = (jx, recent_y, jxr, recent_y + row_h)
            d.rounded_rectangle(box, radius=sp(14), fill=(255, 255, 255, 235),
                                outline=(214, 226, 250, 255), width=max(1, sp(2)))
            d.text((jx + sp(16), recent_y + sp(7)), date_label, font=f(17, 700), fill=INK)
            d.text((jx + sp(16), recent_y + sp(29)), mode_label, font=f(13, 400), fill=INK_MUTED)
            tf = f(14, 700)
            tw = int(text_width(d, tag, tf)) + sp(28)
            th = sp(28)
            tbox = (jxr - tw - sp(14), recent_y + (row_h - th) // 2, jxr - sp(14),
                    recent_y + (row_h + th) // 2)
            rounded_pill(d, tbox, fill=tag_fill, radius=th // 2)
            d.text((tbox[0] + sp(14), tbox[1] + sp(5)), tag, font=tf, fill=tag_ink)
            recent_y += row_h + sp(8)

    return img


# --------------------------------------------------------------------------- #
# Poster / detail / square compositions
# --------------------------------------------------------------------------- #

def make_wide_poster(screenshot: Image.Image | None, font_path: Path | None,
                     title_zh: str, title_en: str, subtitle: str) -> Image.Image:
    canvas = gradient_bg((W, H)).convert("RGBA")
    add_glows(canvas)
    d = ImageDraw.Draw(canvas)

    font_badge = load_font(34, 600, font_path)
    font_title = load_font(168, 700, font_path)
    font_title_en = load_font(104, 700, font_path)
    font_sub = load_font(42, 400, font_path)
    font_chip = load_font(32, 600, font_path)
    font_footer = load_font(30, 400, font_path)

    left_x = 150
    # Badge pill.
    badge_text = "PICO SPATIAL COMPOSE · CLOUDBREATH"
    bw = text_width(d, badge_text, font_badge) + 64
    rounded_pill(d, (left_x, 132, left_x + int(bw), 206), fill=ACCENT, radius=37)
    d.text((left_x + 32, 146), badge_text, font=font_badge, fill=WHITE)

    # Titles.
    d.text((left_x - 6, 250), title_zh, font=font_title, fill=INK)
    d.text((left_x, 470), title_en, font=font_title_en, fill=ACCENT)

    # Subtitle (kept short so it stays above the feature chips).
    draw_text_block(d, subtitle, (left_x, 648), font_sub, INK_SECONDARY,
                    max_width=1020, line_gap=14)

    # Feature chips.
    chips = ["4-7-8 · 方块 · 共振", "三套 CC0 音景混音", "打卡日历 · 连续天数", "离线 · 无账号"]
    cx = left_x
    cy = 900
    for chip in chips:
        cw = int(text_width(d, chip, font_chip)) + 56
        ch = 72
        if cx + cw > 1180:
            cx = left_x
            cy += 92
        rounded_pill(d, (cx, cy, cx + cw, cy + ch), fill=(255, 255, 255, 235),
                     outline=(210, 222, 246, 255), width=2, radius=36)
        d.text((cx + 28, cy + 16), chip, font=font_chip, fill=INK)
        cx += cw + 24

    d.text((left_x, 1300), "github.com/Boulea7/cloudbreath-xr  ·  Offline spatial breathing  ·  PICO Space Program",
           font=font_footer, fill=INK_MUTED)

    # Right-side glass frame with screenshot/mock.
    frame_box = (1230, 300, 2420, 1080)
    decorative_rings(canvas, (1180, 240, 2470, 1140))
    shot = screenshot if screenshot is not None else render_mock_screenshot(
        frame_box[2] - frame_box[0], frame_box[3] - frame_box[1], font_path
    )
    rounded_frame(canvas, shot, frame_box, radius=44)

    # Small floating caption under the frame (brand accent pill, auto width).
    cap_font = load_font(34, 600, font_path)
    cap_text = "呼吸舞台 + 打卡日历"
    cap_w = int(text_width(d, cap_text, cap_font)) + 64
    rounded_pill(d, (1230, 1110, 1230 + cap_w, 1180), fill=ACCENT + (240,), radius=35)
    d.text((1262, 1126), cap_text, font=cap_font, fill=WHITE)

    return canvas.convert("RGB")


def make_detail(screenshot: Image.Image | None, font_path: Path | None,
                caption_zh: str, caption_en: str) -> Image.Image:
    canvas = gradient_bg((W, H), (255, 255, 255), (228, 238, 255)).convert("RGBA")
    add_glows(canvas)
    d = ImageDraw.Draw(canvas)
    font_cap = load_font(92, 700, font_path)
    font_cap_en = load_font(46, 700, font_path)
    d.text((110, 70), caption_zh, font=font_cap, fill=INK)
    d.text((114, 196), caption_en, font=font_cap_en, fill=ACCENT)

    frame_box = (80, 290, 2480, 1360)
    shot = screenshot if screenshot is not None else render_mock_screenshot(
        frame_box[2] - frame_box[0], frame_box[3] - frame_box[1], font_path
    )
    rounded_frame(canvas, shot, frame_box, radius=40)
    return canvas.convert("RGB")


def make_square_poster(icon: Image.Image | None, font_path: Path | None,
                       title_zh: str, title_en: str) -> Image.Image:
    canvas = gradient_bg((SQUARE, SQUARE), (255, 255, 255), (226, 237, 255)).convert("RGBA")
    add_glows(canvas)
    d = ImageDraw.Draw(canvas)
    if icon is not None:
        icon = cover_fit(icon.convert("RGBA"), 460, 460)
        mask = Image.new("L", (460, 460), 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, 460, 460), radius=104, fill=255)
        # Soft shadow under icon.
        sh = Image.new("RGBA", (SQUARE, SQUARE), (0, 0, 0, 0))
        sd = ImageDraw.Draw(sh)
        sd.rounded_rectangle((282, 250, 742, 710), radius=104, fill=(31, 36, 48, 80))
        sh = sh.filter(ImageFilter.GaussianBlur(30))
        canvas.alpha_composite(sh)
        canvas.paste(icon, (282, 220), mask)
    font_title = load_font(118, 700, font_path)
    font_en = load_font(64, 700, font_path)
    zh_w = text_width(d, title_zh, font_title)
    d.text(((SQUARE - zh_w) / 2, 760), title_zh, font=font_title, fill=INK)
    en_w = text_width(d, title_en, font_en)
    d.text(((SQUARE - en_w) / 2, 900), title_en, font=font_en, fill=ACCENT)
    return canvas.convert("RGB")


def save_jpg_limited(image: Image.Image, path: Path, max_bytes: int) -> int:
    quality = 90
    while quality >= 55:
        buf = io.BytesIO()
        image.save(buf, format="JPEG", quality=quality, optimize=True)
        data = buf.getvalue()
        if len(data) <= max_bytes or quality == 55:
            path.write_bytes(data)
            return len(data)
        quality -= 5
    raise RuntimeError("could not compress JPEG under limit")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate Vibe Lab poster/detail/square JPGs.")
    default_root = Path(__file__).resolve().parent.parent
    parser.add_argument("--root", type=Path, default=default_root)
    parser.add_argument("--out-dir", type=Path, default=None, help="Output directory (default: <root>/store)")
    parser.add_argument("--screenshot", type=Path, default=None, help="Real screenshot PNG/JPG (any size)")
    parser.add_argument("--font", type=Path, default=None, help="TTF/OTF font (default: bundled Noto Sans SC)")
    parser.add_argument("--title", default="云息", help="Chinese title")
    parser.add_argument("--title-en", default="Cloudbreath", help="English title")
    parser.add_argument(
        "--subtitle",
        default="三种精确呼吸节律（4-7-8 / 方块 / 共振）· 三套 CC0 空间音景可混音 · "
        "完成自动打卡与连续天数统计，完全离线、无账号、无数据收集。",
    )
    parser.add_argument("--caption", default="空间呼吸舞台 · 三种节律与 CC0 音景混音")
    parser.add_argument("--caption-en", default="Spatial breathing stage · rhythms and CC0 soundscapes")
    args = parser.parse_args(argv)

    root = args.root.resolve()
    out_dir = (args.out_dir or (root / "store")).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)
    font_path = args.font.resolve() if args.font else None

    screenshot = None
    if args.screenshot is not None:
        shot_path = args.screenshot.resolve()
        if not shot_path.exists():
            print(f"ERROR: screenshot not found: {shot_path}", file=sys.stderr)
            return 2
        screenshot = Image.open(shot_path)
        print(f"[..] using screenshot {shot_path} ({screenshot.size})")
    else:
        print("[..] no --screenshot given; rendering built-in Cloudbreath mock artwork")

    poster = make_wide_poster(screenshot, font_path, args.title, args.title_en, args.subtitle)
    detail = make_detail(screenshot, font_path, args.caption, args.caption_en)

    icon = None
    for candidate in (root / "store/icon-1024.jpg",
                     root / "app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png"):
        if candidate.exists():
            icon = Image.open(candidate)
            break
    square = make_square_poster(icon, font_path, args.title, args.title_en)

    outputs = [
        (poster, out_dir / "poster-2560x1440.jpg", (W, H)),
        (detail, out_dir / "detail-1.jpg", (W, H)),
        (square, out_dir / "square-poster-1024.jpg", (SQUARE, SQUARE)),
    ]
    ok = True
    for image, path, expected_size in outputs:
        nbytes = save_jpg_limited(image, path, MAX_JPG_BYTES)
        with Image.open(path) as check:
            size_ok = check.size == expected_size
        size_ok = size_ok and nbytes <= MAX_JPG_BYTES
        ok = ok and size_ok
        print(f"[{'ok' if size_ok else 'FAIL'}] {path.relative_to(root)} "
              f"{expected_size[0]}x{expected_size[1]} JPEG {nbytes // 1024} KiB (limit 5 MiB)")
    if not ok:
        print("ERROR: poster pipeline verification failed.", file=sys.stderr)
        return 1
    print("Poster pipeline complete. Replace the mock detail image with a real headset screenshot before submission.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
