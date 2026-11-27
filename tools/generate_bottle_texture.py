#!/usr/bin/env python3
"""Draws the 16x16 Strength Bottle texture and the pack icon of the Metrion resource pack.

Run from the project root:  python3 tools/generate_bottle_texture.py
Needs Pillow. The picture is defined as text below, so it can be edited without an image program.
"""
from PIL import Image

PALETTE = {
    ".": None,
    "K": (40, 12, 16, 255),     # outline
    "g": (186, 208, 224, 255),  # glass
    "w": (255, 255, 255, 255),  # glass highlight
    "c": (112, 72, 32, 255),    # cork shadow
    "C": (168, 114, 54, 255),   # cork
    "y": (170, 122, 22, 255),   # gold ring shadow
    "Y": (246, 202, 66, 255),   # gold ring
    "L": (226, 48, 40, 255),    # liquid
    "O": (255, 150, 70, 255),   # liquid glow
    "R": (170, 24, 30, 255),    # liquid shade
    "r": (112, 14, 26, 255),    # liquid deep shade
}

ART = [
    "................",
    "......KKKK......",
    "......KcCK......",
    "......KCcK......",
    ".....KyYYyK.....",
    "......KgwK......",
    "......KggK......",
    ".....KKggKK.....",
    "....KgwLLRRK....",
    "...KgwLLLLRRK...",
    "..KgwLLLOLLLRK..",
    "..KgLLLOOLLLRK..",
    "..KgLLLLLLLRRK..",
    "..KgLLRRRRRRrK..",
    "...KKrrrrrrrKK..",
    "....KKKKKKKK....",
]

def render():
    for row in ART:
        assert len(row) == 16, (row, len(row))
    assert len(ART) == 16
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(ART):
        for x, key in enumerate(row):
            colour = PALETTE[key]
            if colour:
                image.putpixel((x, y), colour)
    return image

if __name__ == "__main__":
    texture = render()
    texture.save("resourcepack/assets/metrion/textures/item/strength_bottle.png")
    texture.resize((64, 64), Image.NEAREST).save("resourcepack/pack.png")
    print("written")
