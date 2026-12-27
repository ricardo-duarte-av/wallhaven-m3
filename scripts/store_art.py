#!/usr/bin/env python3
"""Draws the pictures for Google Play that aren't screenshots. Needs Pillow.

docs/play/icon.png is the launcher icon, see drawable/ic_launcher_foreground.xml. docs/play/feature.png is
the banner: wallpapers like those in the screenshots, without text so that it suits every language.
"""
import colorsys
import random

from PIL import Image, ImageDraw, ImageFilter

SCALE = 3  # Drawn larger and reduced, for smooth edges.


def color(hue, saturation, value):
    return tuple(round(c * 255) for c in colorsys.hsv_to_rgb(hue % 360 / 360, saturation, value))


def landscape(width, height, hue, seed, sun, warm=60, horizon=0.55):
    """Like squareArtwork in ScreenshotTest."""
    rng = random.Random(seed)
    top, bottom = color(hue, 0.65, 0.5), color(hue + warm, 0.45, 1)
    sky = Image.new("RGB", (1, height))
    for y in range(height):
        sky.putpixel((0, y), tuple(round(a + (b - a) * y / height) for a, b in zip(top, bottom)))
    image = sky.resize((width, height))
    draw = ImageDraw.Draw(image)
    x, y, radius = sun[0] * width, sun[1] * height, sun[2] * height
    draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color(hue + warm, 0.15, 1))
    for ridge in range(3):
        base = (horizon + ridge * 0.15) * height
        points = [(width * i / 6, base + rng.uniform(-0.075, 0.075) * height) for i in range(7)]
        draw.polygon([(0, height), *points, (width, height)], fill=color(hue + 20 * ridge, 0.6, 0.55 - 0.15 * ridge))
    return image


def icon():
    size = 512 * SCALE
    # The part of the 108 units that launchers show.
    unit = size / 72
    image = Image.new("RGBA", (size, size), "#4A2A86")
    draw = ImageDraw.Draw(image)

    def at(*values):
        return tuple(round((v - 18) * unit) for v in values)

    # The frames behind, of which only the top is visible.
    for left, top, fill in ((38, 30, "#8F6BD8"), (34, 38, "#C3A9F7")):
        draw.rounded_rectangle(at(left, top, 108 - left, top + 12), 4 * unit, fill=fill)
        draw.rectangle(at(left - 1, top + 6, 109 - left, top + 13), fill="#4A2A86")
    draw.rounded_rectangle(at(30, 46, 78, 78), 6 * unit, fill="#FFFFFF")
    draw.ellipse(at(58, 51, 66, 59), fill="#FFB59A")
    draw.polygon([at(*p) for p in ((35, 73), (47, 58), (56, 68), (61, 63), (73, 73))], fill="#4A2A86")
    image.resize((512, 512), Image.LANCZOS).save("docs/play/icon.png")


def feature():
    width, height = 1024 * SCALE, 500 * SCALE
    banner = landscape(width, height, 262, 5, (0.5, -1, 0), horizon=0.6)
    # The outer ones first, so that the middle one ends up in front.
    cards = [(-292, 236, 18, 1, 0.62), (292, 236, 190, 2, 0.35), (-152, 284, 120, 3, 0.4), (152, 284, 330, 4, 0.6),
             (0, 336, 245, 8, 0.64)]
    for offset, tall, hue, seed, sun in cards:
        h, w, r = tall * SCALE, tall * SCALE * 9 // 16, 20 * SCALE
        left, up = width // 2 + offset * SCALE - w // 2, (height - h) // 2
        mask = Image.new("L", (w, h))
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
        shadow = Image.new("L", banner.size)
        shadow.paste(mask.point(lambda v: v * 0.45), (left, up + 8 * SCALE))
        banner.paste(color(262, 0.8, 0.12), (0, 0), shadow.filter(ImageFilter.GaussianBlur(12 * SCALE)))
        banner.paste(landscape(w, h, hue, seed, (sun, 0.34, 0.085)), (left, up), mask)
    banner.resize((1024, 500), Image.LANCZOS).save("docs/play/feature.png")


if __name__ == "__main__":
    icon()
    feature()
