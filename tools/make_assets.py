#!/usr/bin/env python3
"""Makes Bluffsy's art and sounds from docs/brand/bluffsy-logo.png:
the ghost cut out of the logo (res/drawable-nodpi/ghost.webp), launcher icons, the Play icon and res/raw/*.wav.
Run it again after changing the logo. Needs Pillow."""
import math, os, random, struct, wave
from collections import deque
from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ICE = (214, 235, 248, 255)
SR = 22050


def ghost():
    im = Image.open(os.path.join(ROOT, "docs", "brand", "bluffsy-logo.png")).convert("RGBA")
    g = im.crop((250, 40, 1015, 905))
    px = g.load()
    w, h = g.size
    seen = set()
    q = deque([(0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)])
    while q:  # flood-fill the white paper around the ghost to transparent; the ghost's own white stays
        x, y = q.popleft()
        if (x, y) in seen or not (0 <= x < w and 0 <= y < h):
            continue
        seen.add((x, y))
        r, gg, b, a = px[x, y]
        if r > 240 and gg > 240 and b > 240:
            px[x, y] = (255, 255, 255, 0)
            q.extend([(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)])
    return g.crop(g.getbbox())


def icons(gh):
    sizes = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}
    for name, s in sizes.items():
        d = os.path.join(RES, f"mipmap-{name}")
        os.makedirs(d, exist_ok=True)
        fg = Image.new("RGBA", (int(108 * s), int(108 * s)), (0, 0, 0, 0))
        t = gh.copy(); t.thumbnail((int(70 * s), int(70 * s)), Image.LANCZOS)
        fg.alpha_composite(t, ((fg.width - t.width) // 2, (fg.height - t.height) // 2 + int(2 * s)))
        fg.save(os.path.join(d, "ic_launcher_foreground.png"))
        for rnd in (False, True):
            n = int(48 * s)
            big = Image.new("RGBA", (n * 4, n * 4), (0, 0, 0, 0))
            dr = ImageDraw.Draw(big)
            if rnd:
                dr.ellipse((0, 0, n * 4 - 1, n * 4 - 1), fill=ICE)
            else:
                dr.rounded_rectangle((8, 8, n * 4 - 9, n * 4 - 9), radius=n * 4 // 5, fill=ICE)
            big = big.resize((n, n), Image.LANCZOS)
            t = gh.copy(); t.thumbnail((int(n * 0.74), int(n * 0.74)), Image.LANCZOS)
            big.alpha_composite(t, ((n - t.width) // 2, (n - t.height) // 2 + 1))
            big.save(os.path.join(d, "ic_launcher_round.png" if rnd else "ic_launcher.png"))
    play = Image.new("RGBA", (512, 512), ICE)
    t = gh.copy(); t.thumbnail((380, 380), Image.LANCZOS)
    play.alpha_composite(t, ((512 - t.width) // 2, (512 - t.height) // 2 + 8))
    os.makedirs(os.path.join(ROOT, "docs", "store"), exist_ok=True)
    play.convert("RGB").save(os.path.join(ROOT, "docs", "store", "play-icon-512.png"))


def write(name, samples):
    os.makedirs(os.path.join(RES, "raw"), exist_ok=True)
    peak = max(1e-6, max(abs(s) for s in samples))
    with wave.open(os.path.join(RES, "raw", name + ".wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(max(-1, min(1, s / peak * 0.8)) * 32767)) for s in samples))


def tone(freqs, dur, decay=8.0, attack=0.004):
    out = []
    for i in range(int(SR * dur)):
        t = i / SR
        env = min(1.0, t / attack) * math.exp(-decay * t)
        out.append(env * sum(a * math.sin(2 * math.pi * f * t) for f, a in freqs))
    return out


def sounds():
    # paper rustle for the chit
    rnd = random.Random(7); prev = 0.0; paper = []
    n = int(SR * 0.22)
    for i in range(n):
        t = i / n
        prev = prev * 0.55 + rnd.uniform(-1, 1) * 0.45
        paper.append(prev * math.sin(math.pi * t) ** 0.6 * (0.6 + 0.4 * math.sin(40 * t)))
    write("paper", paper)
    write("tick", tone([(1500, 1.0), (3000, 0.3)], 0.035, decay=120))
    write("ding", tone([(784, 1.0), (1176, 0.4)], 0.6, decay=6))
    write("sneaky", tone([(196, 1.0), (233, 0.6)], 0.45, decay=5))
    # three rising notes for a crew win, three falling for an impostor win
    def notes(fs, d=0.16):
        out = []
        for f in fs:
            out += tone([(f, 1.0), (f * 2, 0.25)], d, decay=9)
        return out + tone([(fs[-1], 1.0), (fs[-1] * 2, 0.3)], 0.5, decay=4)
    write("win", notes([523, 659, 784]))
    write("lose", notes([392, 311, 262], 0.2))
    n = int(SR * 0.5)
    write("buzz", [math.exp(-3 * i / SR) * (1 if math.sin(2 * math.pi * 120 * i / SR) > 0 else -1) * 0.5 for i in range(n)])


if __name__ == "__main__":
    g = ghost()
    out = g.copy(); out.thumbnail((560, 640), Image.LANCZOS)
    os.makedirs(os.path.join(RES, "drawable-nodpi"), exist_ok=True)
    out.save(os.path.join(RES, "drawable-nodpi", "ghost.webp"), quality=90)
    icons(g)
    sounds()
    print("assets ok", out.size)
