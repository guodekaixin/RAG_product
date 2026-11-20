"""Create reproducible illustrative phone samples for the local course dataset."""

from pathlib import Path
import random

from PIL import Image, ImageDraw, ImageFilter


ROOT = Path(__file__).resolve().parent
SEED = 20261020


def lerp_color(start, end, ratio):
    return tuple(int(a + (b - a) * ratio) for a, b in zip(start, end))


def make_phone_sample(output_path: Path, index: int):
    rng = random.Random(SEED + index)
    width = height = 512
    bg_top = rng.choice([(234, 239, 244), (241, 234, 226), (228, 239, 232), (238, 233, 243)])
    bg_bottom = rng.choice([(203, 214, 225), (224, 212, 199), (199, 218, 205), (215, 206, 227)])
    image = Image.new("RGB", (width, height))
    pixels = image.load()
    for y in range(height):
        color = lerp_color(bg_top, bg_bottom, y / (height - 1))
        for x in range(width):
            pixels[x, y] = color

    shadow = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    shadow_draw = ImageDraw.Draw(shadow)
    center_x = rng.randint(220, 290)
    center_y = rng.randint(242, 276)
    angle = rng.uniform(-18, 18)
    phone_w = rng.randint(155, 185)
    phone_h = rng.randint(275, 330)
    shadow_draw.rounded_rectangle(
        (center_x - phone_w // 2 + 14, center_y - phone_h // 2 + 18,
         center_x + phone_w // 2 + 20, center_y + phone_h // 2 + 24),
        radius=28,
        fill=(35, 39, 44, 105),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(15)).rotate(angle, resample=Image.Resampling.BICUBIC, center=(center_x, center_y))
    image = Image.alpha_composite(image.convert("RGBA"), shadow)

    phone = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    draw = ImageDraw.Draw(phone)
    left = center_x - phone_w // 2
    top = center_y - phone_h // 2
    right = center_x + phone_w // 2
    bottom = center_y + phone_h // 2
    case_color = rng.choice([(37, 40, 47), (28, 47, 67), (69, 55, 65), (54, 65, 59)])
    draw.rounded_rectangle((left, top, right, bottom), radius=27, fill=case_color, outline=(18, 21, 25), width=5)
    inset = 12
    screen_top = top + inset
    screen_bottom = bottom - inset
    draw.rounded_rectangle((left + inset, screen_top, right - inset, screen_bottom), radius=19, fill=(16, 26, 42))
    screen_color_1 = rng.choice([(46, 122, 180), (117, 85, 162), (41, 139, 104), (191, 96, 74)])
    screen_color_2 = rng.choice([(108, 191, 223), (187, 144, 217), (111, 203, 162), (230, 159, 122)])
    for y in range(screen_top + 4, screen_bottom - 4):
        ratio = (y - screen_top) / max(screen_bottom - screen_top, 1)
        draw.line((left + inset + 4, y, right - inset - 4, y), fill=lerp_color(screen_color_1, screen_color_2, ratio))
    draw.rounded_rectangle((center_x - 23, top + 17, center_x + 23, top + 26), radius=5, fill=(7, 10, 14))
    for offset_y in (0, 1, 2):
        y = screen_top + 52 + offset_y * 52
        for offset_x in (-1, 0, 1):
            x = center_x + offset_x * 44
            color = rng.choice([(255, 241, 124), (246, 157, 102), (118, 226, 212), (238, 180, 240)])
            draw.rounded_rectangle((x - 14, y - 14, x + 14, y + 14), radius=7, fill=color)
    draw.ellipse((right - 45, bottom - 52, right - 24, bottom - 31), fill=(28, 31, 36))
    phone = phone.rotate(angle, resample=Image.Resampling.BICUBIC, center=(center_x, center_y))
    image = Image.alpha_composite(image, phone)
    image.convert("RGB").save(output_path, quality=95)


def main():
    targets = [
        *(ROOT / "data" / "train" / "phone" / f"phone_{i:02d}.png" for i in range(1, 6)),
        *(ROOT / "data" / "val" / "phone" / f"phone_{i:02d}.png" for i in range(6, 8)),
    ]
    for index, target in enumerate(targets, start=1):
        target.parent.mkdir(parents=True, exist_ok=True)
        make_phone_sample(target, index)
    print(f"Generated {len(targets)} phone samples.")


if __name__ == "__main__":
    main()
