from pathlib import Path
import re
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "app/src/main/java/mx/jorge/codt1/Code128Codec.java"
PAYLOAD = "2503524008490007320"

source = JAVA.read_text(encoding="utf-8")
array = source.split("public static final String[] PATTERNS = {", 1)[1].split("};", 1)[0]
patterns = re.findall(r'"([1-4]+)"', array)
assert len(patterns) == 107

symbols = [103, 16 + int(PAYLOAD[0]), 99]
for index in range(1, len(PAYLOAD), 2):
    symbols.append(int(PAYLOAD[index:index + 2]))
checksum = (symbols[0] + sum(value * position for position, value in enumerate(symbols[1:], 1))) % 103
symbols.extend([checksum, 106])

module = 6
symbol_modules = sum(sum(map(int, patterns[value])) for value in symbols)
symbol_width = symbol_modules * module
width = 1000
height = 211
bar_top = 32
bar_height = 120
image = Image.new("RGB", (width, height), "white")
draw = ImageDraw.Draw(image)
x = (width - symbol_width) // 2
for value in symbols:
    bar = True
    for character in patterns[value]:
        segment = int(character) * module
        if bar:
            draw.rectangle((x, bar_top, x + segment - 1, bar_top + bar_height - 1), fill="black")
        x += segment
        bar = not bar

font = ImageFont.load_default(size=26)
draw.text((width / 2, 174), PAYLOAD, fill="black", font=font, anchor="ms")
destination = ROOT / "comparison"
destination.mkdir(exist_ok=True)
image.save(destination / f"CODE128-{PAYLOAD}.png")
assert image.size == (1000, 211)
assert symbol_modules == 156
assert symbol_width == 936
print(f"payload={PAYLOAD} checksum={checksum} symbols={symbols}")
print(f"canvas={width}x{height} symbol={symbol_width}x{bar_height} margins={(width-symbol_width)//2}px")
