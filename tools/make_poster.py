#!/usr/bin/env python3
"""Cloudbreath / 云息 store-material pipeline.

Composes the PICO Vibe Lab / Space Program marketing images from the REAL
Compose screens rendered on the JVM by the Roborazzi/Robolectric screenshot
tests (``app/src/test/kotlin/io/github/boulea7/cloudbreath/screenshot/
StoreScreenScreenshotTest.kt``):

  store/screens/real-stage-inhale-zh.png      main stage, 4-7-8 inhale in
                                               progress (poster + detail-1)
  store/screens/real-stage-ready-zh.png        main stage, first-launch READY
  store/screens/real-stage-ready-en.png        main stage, English locale
  store/screens/real-settings-soundscape-zh.png  Settings subwindow, 3-channel
                                               CC0 soundscape mixer (detail-2)
  store/screens/real-journal-calendar-zh.png   check-in journal calendar
                                               second window (detail-3)
  store/screens/real-journal-companion-zh.png  journal window with the live
                                               breath-companion bar during a
                                               session (detail-6)
  store/screens/real-completion-zh.png         completion panel after real
                                               sessions (detail-4, wide)
  store/screens/real-settings-top-zh.png       Settings top: locale / text
                                               size / transparency / motion
                                               accessibility (detail-5, side)

Regenerate the screenshots first (only needed after UI changes):

  JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \\
  ANDROID_HOME=$HOME/Library/Android/sdk \\
  ./gradlew --no-daemon :app:recordStoreScreens

Then build the store JPGs (Pillow required; the repo ships a local venv):

  .venv/bin/python tools/make_poster.py

Outputs (all exact pixel sizes, JPEG <= 5 MiB):

  store/poster-2560x1440.jpg        wide poster, title left / real stage right
  store/detail-1.jpg                breathing stage (2560x1440)
  store/detail-2.jpg                soundscape mixer / settings (2560x1440)
  store/detail-3.jpg                check-in journal calendar (2560x1440)
  store/detail-4.jpg                completion loop panel (2560x1440, wide)
  store/detail-5.jpg                accessibility settings top (2560x1440, side)
  store/detail-6.jpg                journal companion bar + calendar (side)
  store/square-poster-1024.jpg      Space Program square poster with the icon

``--screenshot PATH`` overrides the stage image used for the poster and
detail-1 (e.g. a future real-headset capture); ``--stage/--settings/
--journal/--companion/--completion/--settings-top`` override the six
detail images independently.

Requirements: Pillow. Install into the project virtualenv:
``python3 -m venv .venv && .venv/bin/pip install pillow``.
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
    )
    raise SystemExit(2)

W, H = 2560, 1440
SQUARE = 1024
MAX_JPG_BYTES = 5 * 1024 * 1024

# ---- Cloudbreath brand palette (mirrors CloudbreathTokens.kt) ----
INK = (35, 32, 26)            # TextPrimary warm ink #23201A
INK_SECONDARY = (76, 70, 60)  # TextSecondary #4C463C
INK_MUTED = (107, 99, 84)     # TextMuted #6B6354 (>= 4.5:1 on the canvas)
ACCENT = (74, 99, 232)        # AccentSurface #4A63E8
ACCENT_DEEP = (58, 82, 201)   # AccentSurfacePressed #3A52C9 (text on light)
WHITE = (255, 255, 255)
BG_TOP = (255, 255, 255)
BG_BOTTOM = (232, 239, 255)   # cool cloud-blue gradient, matches the renders' backdrop
HAIRLINE = (208, 220, 246)    # cool glass hairline (never a dark solid stroke)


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
    """Soft cloud-blue ambient glows (the poster's glass-space lighting)."""
    w, h = canvas.size
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((-w * 0.18, -h * 0.28, w * 0.5, h * 0.55), fill=ACCENT + (38,))
    d.ellipse((w * 0.62, h * 0.55, w * 1.2, h * 1.25), fill=(143, 166, 255, 40))
    d.ellipse((w * 0.35, -h * 0.2, w * 0.9, h * 0.35), fill=(120, 190, 255, 30))
    layer = layer.filter(ImageFilter.GaussianBlur(120))
    canvas.alpha_composite(layer)


def decorative_rings(canvas: Image.Image, box: tuple[int, int, int, int]) -> None:
    # V18 (glass review): the old saturated ACCENT concentric rings read as a
    # blue tech frame around the mockup. Replace them with ultra-low-alpha
    # warm-ink glass rings in the app's TextMuted family (#6B6354 ->
    # (94, 82, 64)), hairline widths, so the decoration supports the warm
    # milk-glass language instead of competing with the real screen.
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    warm_ink = (94, 82, 64)
    for r, alpha, width in ((760, 10, 2), (620, 14, 2), (480, 8, 1)):
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=warm_ink + (alpha,), width=width)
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


def aspect_frame_box(shot: Image.Image, area: tuple[int, int, int, int]) -> tuple[int, int, int, int]:
    """Largest box inside ``area`` that preserves the screenshot aspect ratio."""
    ax0, ay0, ax1, ay1 = area
    aw, ah = ax1 - ax0, ay1 - ay0
    src_ar = shot.size[0] / shot.size[1]
    frame_h = ah
    frame_w = int(frame_h * src_ar)
    if frame_w > aw:
        frame_w = aw
        frame_h = int(frame_w / src_ar)
    fx0 = ax0 + (aw - frame_w) // 2
    fy0 = ay0 + (ah - frame_h) // 2
    return (fx0, fy0, fx0 + frame_w, fy0 + frame_h)


def rounded_frame(
    canvas: Image.Image,
    content: Image.Image,
    box: tuple[int, int, int, int],
    radius: int,
    shadow: bool = True,
    border: bool = True,
) -> None:
    """Paste ``content`` into ``box`` with a rounded mask, soft shadow and a
    light reflective rim (mirrors the white liquid-glass surfaces)."""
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
        # V18: the mockup frame now speaks the app's warm liquid-glass
        # language. The outer rim is a thinner, slightly softer white edge
        # (width 3 / alpha 200); the old inner saturated blue ACCENT frame is
        # removed and replaced by a 1px warm hairline just inside the rim
        # (mirrors CloudbreathTokens.EdgeLight / HairlineStrong).
        bd.rounded_rectangle(box, radius=radius, outline=(255, 255, 255, 200), width=3)
        bd.rounded_rectangle(
            (x0 + 3, y0 + 3, x1 - 3, y1 - 3),
            radius=max(1, radius - 3),
            outline=(94, 82, 64, 46),
            width=1,
        )


def measure_bullet_list(draw: ImageDraw.ImageDraw, items: list[str],
                        font: ImageFont.ImageFont, max_text_width: int, gap: int = 40) -> int:
    """Total pixel height of [draw_bullet_list] for the same inputs."""
    line_h = font.size + 14
    total = 0
    for item in items:
        lines = wrap_cjk(draw, item, font, max_text_width - 44)
        total += len(lines) * line_h + gap - 14
    return total


def draw_bullet_list(
    draw: ImageDraw.ImageDraw,
    items: list[str],
    xy: tuple[int, int],
    max_width: int,
    font: ImageFont.ImageFont,
    gap: int = 34,
    marker_color: tuple[int, int, int] = ACCENT,
    text_fill: tuple[int, int, int] = INK_SECONDARY,
) -> int:
    """Draw brand-dot feature lines with CJK wrapping; returns the y after."""
    x, y = xy
    line_h = font.size + 14
    for item in items:
        lines = wrap_cjk(draw, item, font, max_width - 44)
        dot_cy = y + font.size // 2 + 4
        draw.ellipse((x, dot_cy - 7, x + 14, dot_cy + 7), fill=marker_color)
        ty = y
        for line in lines:
            draw.text((x + 34, ty), line, font=font, fill=text_fill)
            ty += line_h
        y = ty + gap - 14
    return y


# --------------------------------------------------------------------------- #
# Marketing copy (kept from the original Cloudbreath poster pipeline)
# --------------------------------------------------------------------------- #

POSTER_CHIPS = [
    "4-7-8 · 方块 · 共振",
    "三套 CC0 音景混音",
    "打卡日历 · 连续天数",
    "离线 · 无账号",
]

POSTER_SUBTITLE = (
    "三种精确呼吸节律（4-7-8 / 方块 / 共振）· 三套 CC0 空间音景可混音 · "
    "完成自动打卡与连续天数统计，完全离线、无账号、无数据收集。"
)

POSTER_FOOTER = "github.com/Boulea7/cloudbreath-xr  ·  Offline spatial breathing  ·  PICO Space Program"

DETAIL1_CAPTION_ZH = "空间呼吸舞台 · 三种节律与 CC0 音景混音"
DETAIL1_CAPTION_EN = "Spatial breathing stage · rhythms and CC0 soundscapes"

DETAIL2_CAPTION_ZH = "音景混音 · 三通道 CC0 自然声"
DETAIL2_CAPTION_EN = "Soundscape mixer · three CC0 ambient channels"
DETAIL2_BULLETS = [
    "雨 / 森林鸟鸣 / 风：三套 CC0 音景，全部随 APK 离线分发",
    "每个通道独立开关与音量滑块，三路可任意混音",
    "相位轻柔钟声与完成轻音同样由本地音频播放",
    # The detail-2 frame is the settings Subwindow scrolled to the mixer:
    # only the three channel rows plus the fixed header/close button are
    # visible. Keep this line frame-consistent (the cue/haptic/motion
    # toggles live further down the same scroll column and are described in
    # vibelab.yaml / the app itself, not in this composite).
    "设置为独立悬浮子窗口，右上角「关闭」一键收起返回舞台",
]

DETAIL3_CAPTION_ZH = "打卡日历 · 连续天数与练习统计"
DETAIL3_CAPTION_EN = "Check-in journal · streak and practice stats"
DETAIL3_BULLETS = [
    "练习完成自动打卡，月历以五档强度格呈现",
    "连续天数、累计分钟、练习次数、本月打卡一屏汇总",
    "独立第二窗口，与主窗口共享状态实时同步",
    "打卡数据原子写入应用私有目录，含备份与损坏恢复",
]

DETAIL4_CAPTION_ZH = "完成闭环 · 练习完成自动打卡与成长统计"
DETAIL4_CAPTION_EN = "Completion loop · auto check-in and progress"

DETAIL5_CAPTION_ZH = "无障碍 · 中英切换 / 三档字号 / 减少透明度与动效"
DETAIL5_CAPTION_EN = "Accessibility · locale, text size, transparency and motion"
DETAIL5_BULLETS = [
    "中文 / English 即时切换，全部界面文案双语齐备",
    "标准 / 大 / 特大三档字号，所有文字随设置缩放",
    "减少透明度切换纯白实底玻璃，减少动效关闭装饰动画",
    "所有可点区域 ≥60dp，对勾与颜色双通道表达状态",
]

DETAIL6_CAPTION_ZH = "多窗口呼吸伴侣 · 镜像相位并跨窗暂停/继续"
DETAIL6_CAPTION_EN = "Multi-window breath companion · mirror and control across windows"
DETAIL6_BULLETS = [
    "打卡日历第二窗口顶部新增 slim 呼吸伴侣条：吸 / 停 / 呼相位、剩余秒数与相位进度",
    "与主窗口共用同一个 CloudbreathController：相位实时镜像，条尾按钮可跨窗暂停/继续",
    "练习未运行时伴侣条自动隐藏；暂停时云点停脉冲、显示已暂停且按钮换播放 glyph",
    "空日历记录卡提供「开始第一次呼吸」主 CTA；无需任何新权限，纯 Compose 状态共享",
]


# --------------------------------------------------------------------------- #
# Compositions
# --------------------------------------------------------------------------- #

def make_wide_poster(stage: Image.Image, font_path: Path | None,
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
    font_caption = load_font(34, 600, font_path)

    left_x = 150
    chip_right_bound = 1180
    chip_h = 72
    chip_row_step = 92

    # The left column is one measured vertical stack (brand badge -> Chinese
    # title -> English title -> subtitle -> feature chips). Its internal rhythm
    # is preserved, but the whole stack is centred on the 1440 px canvas so
    # the column's visual mass matches the right-hand frame + caption group
    # (bounds y ~300..1132, centre ~716). The URL footer stays pinned near the
    # bottom as a colophon; this removes the old ~260 px hole between the
    # chips and the footer that left the column visually top-heavy.
    badge_text = "PICO SPATIAL COMPOSE · CLOUDBREATH"
    bw = text_width(d, badge_text, font_badge) + 64
    badge_h = 74
    off_badge_text = 14
    off_title_zh = 118   # badge top -> Chinese title draw origin
    off_title_en = 338   # badge top -> English title draw origin
    off_subtitle = 516   # badge top -> subtitle block origin
    off_chips = 768      # badge top -> first chip row top

    # Count wrapped chip rows first so the stack height is exact. The wrapping
    # rule below must stay identical to the draw loop.
    chip_rows = 1
    cx = left_x
    for chip in POSTER_CHIPS:
        cw = int(text_width(d, chip, font_chip)) + 56
        if cx + cw > chip_right_bound:
            chip_rows += 1
            cx = left_x + cw + 24
        else:
            cx += cw + 24
    stack_h = off_chips + chip_h + (chip_rows - 1) * chip_row_step
    stack_top = (H - stack_h) // 2

    # Brand badge: solid accent fill keeps white text at 4.95:1 (WCAG AA).
    badge_y = stack_top
    rounded_pill(d, (left_x, badge_y, left_x + int(bw), badge_y + badge_h),
                 fill=ACCENT, radius=badge_h // 2)
    d.text((left_x + 32, badge_y + off_badge_text), badge_text,
           font=font_badge, fill=WHITE)

    # Titles (title left; the real stage screen sits on the right).
    d.text((left_x - 6, stack_top + off_title_zh), title_zh,
           font=font_title, fill=INK)
    d.text((left_x, stack_top + off_title_en), title_en,
           font=font_title_en, fill=ACCENT_DEEP)

    # Subtitle.
    draw_text_block(d, subtitle, (left_x, stack_top + off_subtitle), font_sub,
                    INK_SECONDARY, max_width=1020, line_gap=14)

    # Feature chips (wrap into rows within the left column).
    cx = left_x
    cy = stack_top + off_chips
    for chip in POSTER_CHIPS:
        cw = int(text_width(d, chip, font_chip)) + 56
        if cx + cw > chip_right_bound:
            cx = left_x
            cy += chip_row_step
        rounded_pill(d, (cx, cy, cx + cw, cy + chip_h), fill=(255, 255, 255, 235),
                     outline=HAIRLINE + (255,), width=2, radius=chip_h // 2)
        d.text((cx + 28, cy + 16), chip, font=font_chip, fill=INK)
        cx += cw + 24

    # Footer colophon, pinned to the bottom edge.
    d.text((left_x, H - 140), POSTER_FOOTER, font=font_footer, fill=INK_MUTED)

    # Right-side real stage screenshot in an aspect-matched glass frame
    # (2240x1360 ~= 1190x722, so the whole UI is visible without cropping).
    frame_box = (1230, 300, 2420, 1022)
    decorative_rings(canvas, (1180, 240, 2470, 1140))
    rounded_frame(canvas, stage, frame_box, radius=44)

    # Floating caption pill under the frame (original stage caption copy).
    # Opaque accent keeps the white caption at 4.95:1 even after JPEG encoding;
    # a translucent fill over the light gradient would drop it to ~4.52:1.
    caption = DETAIL1_CAPTION_ZH
    cap_w = int(text_width(d, caption, font_caption)) + 64
    rounded_pill(d, (1230, 1062, 1230 + cap_w, 1132), fill=ACCENT, radius=35)
    d.text((1262, 1078), caption, font=font_caption, fill=WHITE)

    return canvas.convert("RGB")


def make_detail_wide(shot: Image.Image, font_path: Path | None,
                     caption_zh: str, caption_en: str) -> Image.Image:
    """Detail image for the wide stage shot: caption band + aspect-matched frame."""
    canvas = gradient_bg((W, H), (255, 255, 255), (228, 238, 255)).convert("RGBA")
    add_glows(canvas)
    d = ImageDraw.Draw(canvas)

    font_cap = load_font(92, 700, font_path)
    font_cap_en = load_font(46, 700, font_path)
    d.text((110, 70), caption_zh, font=font_cap, fill=INK)
    d.text((114, 196), caption_en, font=font_cap_en, fill=ACCENT_DEEP)

    area = (80, 280, 2480, 1408)
    frame_box = aspect_frame_box(shot, area)
    decorative_rings(canvas, (frame_box[0] - 120, frame_box[1] - 80,
                              frame_box[2] + 120, frame_box[3] + 80))
    rounded_frame(canvas, shot, frame_box, radius=40)
    return canvas.convert("RGB")


def make_detail_side(shot: Image.Image, font_path: Path | None,
                     caption_zh: str, caption_en: str, bullets: list[str],
                     frame_side: str) -> Image.Image:
    """Detail image for a portrait/near-square screen: caption band,
    aspect-matched frame on one side, bullet list in a glass card on the other."""
    canvas = gradient_bg((W, H), (255, 255, 255), (228, 238, 255)).convert("RGBA")
    add_glows(canvas)
    d = ImageDraw.Draw(canvas)

    font_cap = load_font(76, 700, font_path)
    font_cap_en = load_font(38, 700, font_path)
    font_bullet = load_font(36, 500, font_path)
    d.text((110, 60), caption_zh, font=font_cap, fill=INK)
    d.text((114, 160), caption_en, font=font_cap_en, fill=ACCENT_DEEP)

    top, bottom = 250, 1408
    if frame_side == "right":
        frame_area = (1500, top, 2470, bottom)
        bullet_x = 118
        bullet_max_w = 1300
    else:  # frame on the left, bullets on the right
        frame_area = (90, top, 1560, bottom)
        bullet_x = 1640
        bullet_max_w = 820

    frame_box = aspect_frame_box(shot, frame_area)
    rounded_frame(canvas, shot, frame_box, radius=40)

    # Tight glass card around the bullet list, vertically centred on the frame.
    block_h = measure_bullet_list(d, bullets, font_bullet, bullet_max_w, gap=40)
    pad_x, pad_y = 36, 44
    card_w = bullet_max_w + 34 + pad_x * 2
    card_h = block_h + pad_y * 2
    card_x = bullet_x - pad_x
    card_y0 = int((frame_box[1] + frame_box[3]) / 2 - card_h / 2)
    card_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    cd = ImageDraw.Draw(card_layer)
    cd.rounded_rectangle((card_x, card_y0, card_x + card_w, card_y0 + card_h),
                         radius=36, fill=(255, 255, 255, 214),
                         outline=HAIRLINE + (255,), width=2)
    canvas.alpha_composite(card_layer)
    draw_bullet_list(d, bullets, (bullet_x, card_y0 + pad_y), bullet_max_w,
                     font_bullet, gap=40)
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
        # Soft shadow under the icon.
        sh = Image.new("RGBA", (SQUARE, SQUARE), (0, 0, 0, 0))
        sd = ImageDraw.Draw(sh)
        sd.rounded_rectangle((282, 250, 742, 710), radius=104, fill=(31, 36, 48, 80))
        sh = sh.filter(ImageFilter.GaussianBlur(30))
        canvas.alpha_composite(sh)
        canvas.paste(icon, (282, 220), mask)
        bd = ImageDraw.Draw(canvas)
        bd.rounded_rectangle((282, 220, 742, 680), radius=104, outline=(255, 255, 255, 235), width=4)

    font_title = load_font(118, 700, font_path)
    font_en = load_font(64, 700, font_path)
    zh_w = text_width(d, title_zh, font_title)
    d.text(((SQUARE - zh_w) / 2, 760), title_zh, font=font_title, fill=INK)
    en_w = text_width(d, title_en, font_en)
    d.text(((SQUARE - en_w) / 2, 900), title_en, font=font_en, fill=ACCENT_DEEP)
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


def load_shot(path: Path, role: str) -> Image.Image:
    if not path.exists():
        print(f"ERROR: {role} screenshot not found: {path}", file=sys.stderr)
        print("       Generate the real Compose screens first:", file=sys.stderr)
        print("       JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 "
              "ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew --no-daemon :app:recordStoreScreens",
              file=sys.stderr)
        raise SystemExit(2)
    img = Image.open(path)
    print(f"[..] {role}: {path} ({img.size[0]}x{img.size[1]})")
    return img


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(
        description="Generate Cloudbreath store poster/detail/square JPGs from real Compose screenshots."
    )
    default_root = Path(__file__).resolve().parent.parent
    parser.add_argument("--root", type=Path, default=default_root)
    parser.add_argument("--out-dir", type=Path, default=None, help="Output directory (default: <root>/store)")
    parser.add_argument("--screens-dir", type=Path, default=None, help="Screenshot directory (default: <root>/store/screens)")
    parser.add_argument("--stage", type=Path, default=None,
                        help="Stage screenshot (default: store/screens/real-stage-inhale-zh.png)")
    parser.add_argument("--settings", type=Path, default=None,
                        help="Settings/soundscape screenshot (default: store/screens/real-settings-soundscape-zh.png)")
    parser.add_argument("--journal", type=Path, default=None,
                        help="Journal calendar screenshot (default: store/screens/real-journal-calendar-zh.png)")
    parser.add_argument("--companion", type=Path, default=None,
                        help="Journal companion-bar screenshot (default: store/screens/real-journal-companion-zh.png)")
    parser.add_argument("--completion", type=Path, default=None,
                        help="Completion panel screenshot (default: store/screens/real-completion-zh.png)")
    parser.add_argument("--settings-top", type=Path, default=None,
                        help="Settings top / accessibility screenshot (default: store/screens/real-settings-top-zh.png)")
    parser.add_argument("--screenshot", type=Path, default=None,
                        help="Override the stage image for the poster and detail-1 (e.g. a headset capture)")
    parser.add_argument("--font", type=Path, default=None, help="TTF/OTF font (default: bundled Noto Sans SC)")
    parser.add_argument("--title", default="云息", help="Chinese title")
    parser.add_argument("--title-en", default="Cloudbreath", help="English title")
    parser.add_argument("--subtitle", default=POSTER_SUBTITLE)
    parser.add_argument("--caption", default=DETAIL1_CAPTION_ZH, help="detail-1 Chinese caption")
    parser.add_argument("--caption-en", default=DETAIL1_CAPTION_EN, help="detail-1 English caption")
    args = parser.parse_args(argv)

    root = args.root.resolve()
    out_dir = (args.out_dir or (root / "store")).resolve()
    screens_dir = (args.screens_dir or (root / "store" / "screens")).resolve()
    out_dir.mkdir(parents=True, exist_ok=True)
    font_path = args.font.resolve() if args.font else None

    stage_path = (args.screenshot or args.stage or (screens_dir / "real-stage-inhale-zh.png")).resolve()
    settings_path = (args.settings or (screens_dir / "real-settings-soundscape-zh.png")).resolve()
    journal_path = (args.journal or (screens_dir / "real-journal-calendar-zh.png")).resolve()
    companion_path = (args.companion or (screens_dir / "real-journal-companion-zh.png")).resolve()
    completion_path = (args.completion or (screens_dir / "real-completion-zh.png")).resolve()
    settings_top_path = (args.settings_top or (screens_dir / "real-settings-top-zh.png")).resolve()

    stage = load_shot(stage_path, "stage")
    settings = load_shot(settings_path, "settings")
    journal = load_shot(journal_path, "journal")
    companion = load_shot(companion_path, "companion")
    completion = load_shot(completion_path, "completion")
    settings_top = load_shot(settings_top_path, "settings-top")

    poster = make_wide_poster(stage, font_path, args.title, args.title_en, args.subtitle)
    detail1 = make_detail_wide(stage, font_path, args.caption, args.caption_en)
    detail2 = make_detail_side(
        settings, font_path, DETAIL2_CAPTION_ZH, DETAIL2_CAPTION_EN,
        DETAIL2_BULLETS, frame_side="right",
    )
    detail3 = make_detail_side(
        journal, font_path, DETAIL3_CAPTION_ZH, DETAIL3_CAPTION_EN,
        DETAIL3_BULLETS, frame_side="left",
    )
    detail4 = make_detail_wide(
        completion, font_path, DETAIL4_CAPTION_ZH, DETAIL4_CAPTION_EN,
    )
    detail5 = make_detail_side(
        settings_top, font_path, DETAIL5_CAPTION_ZH, DETAIL5_CAPTION_EN,
        DETAIL5_BULLETS, frame_side="right",
    )
    detail6 = make_detail_side(
        companion, font_path, DETAIL6_CAPTION_ZH, DETAIL6_CAPTION_EN,
        DETAIL6_BULLETS, frame_side="right",
    )

    icon = None
    for candidate in (root / "store/icon-1024.jpg",
                     root / "app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png"):
        if candidate.exists():
            icon = Image.open(candidate)
            print(f"[..] icon: {candidate} ({icon.size[0]}x{icon.size[1]})")
            break
    square = make_square_poster(icon, font_path, args.title, args.title_en)

    outputs = [
        (poster, out_dir / "poster-2560x1440.jpg", (W, H)),
        (detail1, out_dir / "detail-1.jpg", (W, H)),
        (detail2, out_dir / "detail-2.jpg", (W, H)),
        (detail3, out_dir / "detail-3.jpg", (W, H)),
        (detail4, out_dir / "detail-4.jpg", (W, H)),
        (detail5, out_dir / "detail-5.jpg", (W, H)),
        (detail6, out_dir / "detail-6.jpg", (W, H)),
        (square, out_dir / "square-poster-1024.jpg", (SQUARE, SQUARE)),
    ]
    ok = True
    for image, path, expected_size in outputs:
        nbytes = save_jpg_limited(image, path, MAX_JPG_BYTES)
        with Image.open(path) as check:
            size_ok = check.size == expected_size
        size_ok = size_ok and nbytes <= MAX_JPG_BYTES
        ok = ok and size_ok
        try:
            display_path = path.relative_to(root)
        except ValueError:
            # --out-dir may point outside --root; fall back to the absolute path.
            display_path = path
        print(f"[{'ok' if size_ok else 'FAIL'}] {display_path} "
              f"{expected_size[0]}x{expected_size[1]} JPEG {nbytes // 1024} KiB (limit 5 MiB)")
    if not ok:
        print("ERROR: poster pipeline verification failed.", file=sys.stderr)
        return 1
    print("Poster pipeline complete: all store images use real Compose JVM renders.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
