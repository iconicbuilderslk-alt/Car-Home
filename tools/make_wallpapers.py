"""Paints Car Home's wallpapers at 3840x2160 (4K). Usage: python3 make_wallpapers.py OUTDIR [name ...]"""
import os
import sys
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter

W, H = 3840, 2160
S = W / 1920.0  # pixel sizes below were tuned at 1920 wide
Y, X = np.mgrid[0:H, 0:W].astype(np.float32)
Y /= H
X /= W


def hexc(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) / 255.0 for i in (0, 2, 4)], np.float32)


def grad(stops, t):
    """stops: [(pos, '#hex'), ...]; t: array -> RGB array."""
    t = np.clip(t, 0, 1)
    out = np.zeros(t.shape + (3,), np.float32)
    pos = [s[0] for s in stops]
    cols = [hexc(s[1]) for s in stops]
    for c in range(3):
        out[..., c] = np.interp(t, pos, [col[c] for col in cols])
    return out


def resize(a, w, h):
    return np.asarray(Image.fromarray(a.astype(np.float32), mode='F').resize((w, h), Image.BICUBIC))


def fbm(rng, base=4, octaves=5, aspect=(1, 1), w=W, h=H):
    out = np.zeros((h, w), np.float32)
    amp, total = 1.0, 0.0
    for o in range(octaves):
        gw = max(2, int(base * aspect[0] * 2 ** o))
        gh = max(2, int(base * aspect[1] * 2 ** o))
        out += amp * resize(rng.random((gh, gw), dtype=np.float32), w, h)
        total += amp
        amp *= 0.5
    return out / total


def line1d(rng, base=6, octaves=5):
    v = np.zeros(W, np.float32)
    amp, total = 1.0, 0.0
    for o in range(octaves):
        n = base * 2 ** o
        v += amp * resize(rng.random((1, n), dtype=np.float32), W, 1)[0]
        total += amp
        amp *= 0.5
    return v / total


def smooth(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


def layer(img, color, mask):
    m = mask[..., None]
    return img * (1 - m) + color * m


def stars(rng, img, count, ymax=1.0, size=1.0, bright=1.0):
    acc = np.zeros((H, W), np.float32)
    count = int(count * S * S)
    size *= S
    xs = rng.integers(0, W, count)
    ys = (rng.random(count) ** 1.3 * ymax * H).astype(int).clip(0, H - 1)
    acc[ys, xs] = rng.random(count) ** 5 * 2.2 * bright
    glow = gaussian_filter(acc, size) * 3 + gaussian_filter(acc, size * 3) * 2
    return img + glow[..., None] * np.array([0.9, 0.95, 1.0], np.float32)


def vignette(img, k=0.35):
    d = np.sqrt((X - 0.5) ** 2 * 1.2 + (Y - 0.5) ** 2)
    return img * (1 - k * smooth(0.3, 0.85, d))[..., None]


def ridge(rng, y0, amp, base=5, octaves=6, soft=0.002):
    r = y0 - amp * line1d(rng, base, octaves)
    return smooth(r[None, :] - soft, r[None, :] + soft, Y)


# ---------------------------------------------------------------- wallpapers

def aurora(rng):
    img = grad([(0, '#02040c'), (0.55, '#06142a'), (1, '#0a1f2e')], Y)
    img = stars(rng, img, 1400, 0.75, 0.55, 0.8)
    streak = fbm(rng, 3, 6, aspect=(8, 0.5))
    for c, cy, amp, w, inten in [('#2ee6a6', 0.42, 0.10, 0.10, 1.0), ('#22d3ee', 0.30, 0.07, 0.07, 0.6),
                                 ('#a78bfa', 0.22, 0.05, 0.06, 0.45)]:
        wave = line1d(rng, 3, 4)
        centre = cy + amp * (wave - 0.5) * 2
        d = (Y - centre[None, :])
        band = np.exp(-(np.maximum(d, 0) / (w * 1.6)) ** 2) * np.exp(-(np.minimum(d, 0) / (w * 0.35)) ** 2)
        band *= (0.35 + 0.65 * streak) ** 2
        img += band[..., None] * hexc(c) * inten
    img = layer(img, hexc('#050b12'), ridge(rng, 0.86, 0.16, 4))
    img = layer(img, hexc('#020508'), ridge(rng, 0.95, 0.10, 6))
    return vignette(img, 0.3)


def sunset(rng):
    img = grad([(0, '#160f3a'), (0.3, '#4c1d95'), (0.5, '#c2410c'), (0.62, '#fbbf24'), (0.63, '#fbbf24'), (1, '#fbbf24')], Y)
    d = np.sqrt(((X - 0.62) * 1.78) ** 2 + (Y - 0.6) ** 2)
    img += (np.exp(-(d / 0.07) ** 2) * 0.9 + np.exp(-(d / 0.3) ** 2) * 0.35)[..., None] * hexc('#ffd28a')
    cols = ['#7c3a8f', '#58256f', '#3b1650', '#220b31', '#12061c']
    for i, c in enumerate(cols):
        img = layer(img, hexc(c), ridge(rng, 0.60 + i * 0.085, 0.10 + i * 0.03, 3 + i, 6, 0.0015))
    return vignette(img, 0.25)


def neon(rng):
    img = grad([(0, '#0b0420'), (0.45, '#2a0b4a'), (0.58, '#5b1065'), (0.585, '#12031f'), (1, '#05010b')], Y)
    img = stars(rng, img, 900, 0.5, 0.6, 0.5)
    d = np.sqrt(((X - 0.5) * 1.78) ** 2 + (Y - 0.43) ** 2)
    sun = smooth(0.205, 0.2, d)
    stripes = np.where(Y > 0.43, (np.sin((Y - 0.43) * 260) > -0.2 + (Y - 0.43) * 6).astype(np.float32), 1)
    sun *= stripes * (Y < 0.585)
    sun_col = grad([(0.23, '#ffe066'), (0.45, '#ff7aa8'), (0.58, '#ff3ea5')], Y)
    img = img * (1 - sun[..., None]) + sun_col * sun[..., None]
    img += (np.exp(-(d / 0.35) ** 2) * 0.25 * (Y < 0.585))[..., None] * hexc('#ff4fa3')
    floor = Y > 0.585
    z = np.where(floor, 1.0 / np.maximum(Y - 0.585, 1e-3), 0)
    gx = np.abs(((X - 0.5) * z * 0.9) % 1 - 0.5)
    gz = np.abs((z * 0.12) % 1 - 0.5)
    lines = (np.exp(-(gx / (0.02 + 0.002 * z)) ** 2) + np.exp(-(gz / (0.015 + 0.0005 * z)) ** 2)) * floor
    lines *= smooth(0.585, 0.75, Y)
    lines = np.clip(lines, 0, 1)
    glow = gaussian_filter(lines, 3 * S)
    img += (lines * 0.9 + glow * 1.2)[..., None] * hexc('#e040fb')
    return vignette(img, 0.3)


def carbon(rng):
    s = 26.0 * S
    px, py = X * W, Y * H
    u, v = (px + py) / s, (px - py) / s
    cell = (np.floor(u) + np.floor(v)) % 2
    fu, fv = u % 1, v % 1
    shade = np.where(cell > 0, np.sin(fu * np.pi), np.sin(fv * np.pi)) ** 0.8
    base = 0.07 + 0.10 * shade
    sheen = np.exp(-((X * 0.8 + Y * 0.6 - 0.75) / 0.18) ** 2) * 0.22 * shade
    v = base + sheen
    img = np.stack([v * 0.95, v * 0.98, v * 1.05], -1)
    img += fbm(rng, 2, 3)[..., None] * 0.03
    return vignette(img, 0.45)


def city(rng):
    img = grad([(0, '#04060c'), (0.6, '#0a0f1e'), (1, '#120a14')], Y)
    acc = np.zeros((H // 2, W // 2, 3), np.float32)
    pal = [hexc(c) for c in ['#ffb547', '#ff6b4a', '#ffd9a0', '#6fb7ff', '#ff4f6d', '#ffe8c4']]
    yy, xx = np.mgrid[0:H // 2, 0:W // 2].astype(np.float32)
    for _ in range(75):
        r = rng.uniform(10, 60) * S
        cx, cy = rng.uniform(0, W // 2), (0.35 + 0.65 * rng.random() ** 0.7) * H // 2
        d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
        disc = smooth(r, r - 2.5 * S, d) * (0.6 + 0.4 * smooth(r * 0.2, r, d))
        acc += disc[..., None] * pal[rng.integers(len(pal))] * rng.uniform(0.10, 0.40)
    acc = np.stack([resize(gaussian_filter(acc[..., c], 1.5 * S), W, H) for c in range(3)], -1)
    img = 1 - (1 - img) * (1 - np.clip(acc, 0, 1))
    return vignette(img, 0.35)


def ocean(rng):
    img = grad([(0, '#0e5a8a'), (0.35, '#073b63'), (1, '#020c1c')], Y)
    rays = fbm(rng, 2, 4, aspect=(10, 0.3))
    ang = (X - 0.5) - (Y * 0.35) * (X - 0.5)
    ray = resize(rays[0:1, :], W, 1)[0]
    raymap = np.interp((ang + 0.6) / 1.2, np.linspace(0, 1, W), ray)
    img += ((raymap ** 3) * np.exp(-Y * 2.5) * 0.5)[..., None] * hexc('#7fd3ff')
    caust = gaussian_filter(np.abs(fbm(rng, 14, 2) - 0.5) * 2, 3 * S)
    img += (smooth(0.10, 0.0, caust) * np.exp(-Y * 3.5) * 0.07)[..., None] * hexc('#bfeaff')
    img = stars(rng, img, 500, 1.0, 1.2, 0.25)
    return vignette(img, 0.35)


def graphite(rng):
    img = grad([(0, '#15171c'), (1, '#0a0b0e')], Y)
    acc = np.zeros((H, W), np.float32)
    accent = np.zeros((H, W), np.float32)
    for i in range(46):
        ph = rng.uniform(0, 6.28)
        y0 = 0.25 + i * 0.012
        yl = y0 + 0.12 * np.sin(X * 4.2 + ph * 0.15 + i * 0.05) + 0.05 * np.sin(X * 9 + i * 0.2)
        d = np.abs(Y - yl)
        l = np.exp(-(d / 0.0011) ** 2)
        (accent if i % 11 == 5 else acc)[...] += l
    img += (acc * 0.10 + gaussian_filter(acc, 2 * S) * 0.05)[..., None] * hexc('#c9d2e0')
    img += (accent * 0.6 + gaussian_filter(accent, 4 * S) * 0.6)[..., None] * hexc('#38bdf8')
    return vignette(img, 0.4)


def hills(rng):
    img = grad([(0, '#c9d8d2'), (0.45, '#e7eee6'), (1, '#e7eee6')], Y)
    cols = ['#9fb8a8', '#7c9c88', '#5b7f69', '#3f624d', '#284434', '#162a20']
    for i, c in enumerate(cols):
        top = 0.38 + i * 0.1
        m = ridge(rng, top + 0.06, 0.09 + i * 0.012, 3 + i, 6, 0.0015)
        mist = smooth(top - 0.02, top + 0.16, Y) * 0.45
        col = hexc(c)[None, None, :] * (1 - mist[..., None]) + hexc('#dfe8e2') * mist[..., None]
        img = img * (1 - m[..., None]) + col * m[..., None]
    return vignette(img, 0.2)


def trails(rng):
    img = grad([(0, '#03060f'), (0.55, '#0b1530'), (1, '#060812')], Y)
    img = stars(rng, img, 700, 0.45, 0.6, 0.4)
    img = layer(img, hexc('#04060b'), ridge(rng, 0.62, 0.12, 8, 5, 0.001))
    red = np.zeros((H, W), np.float32)
    white = np.zeros((H, W), np.float32)
    for i in range(16):
        k = rng.uniform(-0.05, 0.05)
        yl = 0.72 + i * 0.008 + 0.09 * (X - 0.5) ** 2 * 4 * 0.5 + k * (X - 0.3)
        d = np.abs(Y - yl)
        l = np.exp(-(d / rng.uniform(0.0008, 0.0022)) ** 2) * rng.uniform(0.5, 1.0)
        (red if i % 2 else white)[...] += l
    img += (red + gaussian_filter(red, 6 * S) * 2.0)[..., None] * hexc('#ff3b30')
    img += (white + gaussian_filter(white, 6 * S) * 2.0)[..., None] * hexc('#ffe9c2')
    return vignette(img, 0.35)


def galaxy(rng):
    img = grad([(0, '#03030a'), (1, '#0a0a1a')], Y)
    t = (X * 0.8 - Y * 0.9 + 0.25)
    band = np.exp(-(t / 0.16) ** 2)
    dust = fbm(rng, 4, 6)
    core = band * (0.4 + dust) ** 2
    img += (core * 0.35)[..., None] * grad([(0, '#a78bfa'), (0.5, '#f5d0fe'), (1, '#fde68a')], X)
    img -= (band * smooth(0.55, 0.75, fbm(rng, 6, 5)) * 0.25)[..., None]
    img = stars(rng, np.clip(img, 0, 1), 3200, 1.0, 0.5, 1.0)
    img = layer(img, hexc('#020205'), ridge(rng, 0.93, 0.12, 5, 6, 0.001))
    return vignette(img, 0.3)


def dunes(rng):
    img = grad([(0, '#f6c28b'), (0.4, '#fbe0b8'), (1, '#fbe0b8')], Y)
    cols = ['#e7a96b', '#d98f4f', '#c4763a', '#a85f2a', '#87461d']
    for i, c in enumerate(cols):
        y0 = 0.45 + i * 0.12
        r = y0 - (0.08 + 0.02 * i) * np.sin(X[0] * (2.4 + i * 0.5) + rng.uniform(0, 6)) - 0.03 * line1d(rng, 4, 3)
        m = smooth(r[None, :] - 0.0015, r[None, :] + 0.0015, Y)
        lit = smooth(r[None, :], r[None, :] + 0.12, Y)
        col = hexc(c) * (1.12 - 0.25 * lit[..., None])
        img = img * (1 - m[..., None]) + col * m[..., None]
    return vignette(img, 0.25)


def glacier(rng):
    img = grad([(0, '#0b2540'), (1, '#071629')], Y)
    acc = np.zeros((H // 2, W // 2, 3), np.float32)
    yy, xx = np.mgrid[0:H // 2, 0:W // 2].astype(np.float32)
    for _ in range(26):
        cx, cy = rng.uniform(0, W // 2), rng.uniform(0, H // 2)
        rx, ry = rng.uniform(80, 300) * S, rng.uniform(30, 120) * S
        a = rng.uniform(0, 3.14)
        dx, dy = xx - cx, yy - cy
        u = (dx * np.cos(a) + dy * np.sin(a)) / rx
        v = (-dx * np.sin(a) + dy * np.cos(a)) / ry
        m = smooth(1.0, 0.92, np.sqrt(u * u + v * v)) * (0.6 + 0.4 * smooth(0.0, 1.0, u + 1) )
        acc += m[..., None] * hexc(['#7dd3fc', '#a5b4fc', '#67e8f9', '#e0f2fe'][rng.integers(4)]) * rng.uniform(0.06, 0.16)
    acc = np.stack([resize(gaussian_filter(acc[..., c], 2.5 * S), W, H) for c in range(3)], -1)
    img = img + acc
    return vignette(img, 0.3)


ALL = dict(aurora=aurora, sunset=sunset, neon=neon, carbon=carbon, city=city, ocean=ocean,
           graphite=graphite, hills=hills, trails=trails, galaxy=galaxy, dunes=dunes, glacier=glacier)


# ---------------------------------------------------------------- Sri Lanka-inspired scenes (original artwork)

from PIL import ImageDraw


def draw_mask(fn):
    """Draw with PIL at full size and return a soft 0..1 mask."""
    im = Image.new('L', (W, H), 0)
    fn(ImageDraw.Draw(im))
    return gaussian_filter(np.asarray(im, np.float32) / 255.0, 0.8 * S)


def teahills(rng):
    img = grad([(0, '#cfe3ec'), (0.35, '#eef1e4'), (1, '#eef1e4')], Y)
    d = np.sqrt(((X - 0.75) * 1.78) ** 2 + (Y - 0.22) ** 2)
    img += (np.exp(-(d / 0.25) ** 2) * 0.25)[..., None] * hexc('#fff3c4')
    cols = ['#a9c3b0', '#86ab90', '#5f9068', '#3f7a4a', '#2c6338', '#1c4a27']
    for i, c in enumerate(cols):
        top = 0.30 + i * 0.105
        r = top - (0.08 + i * 0.015) * line1d(rng, 3 + i, 6)
        m = smooth(r[None, :] - 0.0015, r[None, :] + 0.0015, Y)
        col = hexc(c)[None, None, :] * np.ones((H, W, 1), np.float32)
        if i >= 2:  # rows of tea bushes following the slope
            rows = 0.5 + 0.5 * np.sin((Y - r[None, :]) * (260 - i * 25) + line1d(rng, 4, 3)[None, :] * 6)
            col = col * (0.82 + 0.22 * rows[..., None])
        mist = smooth(top - 0.02, top + 0.14, Y) * (0.5 - i * 0.07)
        col = col * (1 - mist[..., None]) + hexc('#e6eee6') * mist[..., None]
        img = img * (1 - m[..., None]) + col * m[..., None]
    return vignette(img, 0.2)


def palm(draw, x0, y0, h, lean, rng, color=0):
    pts = []
    for t in np.linspace(0, 1, 40):
        pts.append((x0 + lean * h * t ** 2, y0 - h * t))
    for i in range(len(pts) - 1):
        wdt = int((14 - 8 * i / len(pts)) * S)
        draw.line([pts[i], pts[i + 1]], fill=255, width=max(2, wdt))
    tx, ty = pts[-1]
    for k in range(13):
        ang = -np.pi / 2 + (k - 6) * 0.36 + rng.uniform(-0.08, 0.08)
        length = h * rng.uniform(0.30, 0.42)
        prev = (tx, ty)
        for t in np.linspace(0.04, 1, 24):
            droop = t * t
            px = tx + np.cos(ang) * length * t
            py = ty + np.sin(ang) * length * t + droop * length * (0.25 + 0.55 * abs(np.cos(ang)))
            draw.line([prev, (px, py)], fill=255, width=max(2, int(S * (15 * (1 - t) + 3))))
            if t > 0.12:
                dx, dy = px - prev[0], py - prev[1]
                n = np.hypot(dx, dy) + 1e-6
                nx, ny = -dy / n, dx / n
                leaf = length * 0.13 * (1 - 0.6 * t)
                for sgn in (1, -1):
                    draw.line([(px, py), (px + sgn * nx * leaf + dx / n * leaf * 0.5,
                                          py + sgn * ny * leaf + dy / n * leaf * 0.5 + leaf * 0.55)],
                              fill=255, width=max(1, int(3 * S)))
            prev = (px, py)


def coast(rng):
    sky = grad([(0, '#141a3d'), (0.3, '#3b2b6b'), (0.5, '#c2547a'), (0.6, '#ffb36b')], Y)
    hz = 0.6
    sea_t = (Y - hz) / (1 - hz)
    sea = grad([(0, '#e98a6a'), (0.15, '#5b3d6e'), (1, '#0f1530')], sea_t)
    img = np.where((Y < hz)[..., None], sky, sea)
    d = np.sqrt(((X - 0.55) * 1.78) ** 2 + (Y - (hz - 0.02)) ** 2)
    img += (np.exp(-(d / 0.035) ** 2) * 1.2 + np.exp(-(d / 0.22) ** 2) * 0.35)[..., None] * hexc('#ffd7a0') * (Y < hz)[..., None]
    streak = np.exp(-((X - 0.55) / (0.02 + 0.25 * np.maximum(Y - hz, 0))) ** 2) * (Y > hz)
    waves = 0.5 + 0.5 * np.sin((Y - hz) * 900 / np.maximum(Y - hz + 0.02, 0.02) ** 0.3 + fbm(rng, 6, 3) * 8)
    img += (streak * waves * 0.55)[..., None] * hexc('#ffc58a')
    mask = draw_mask(lambda dr: (palm(dr, 0.10 * W, 1.02 * H, 0.75 * H, 0.18, rng),
                                 palm(dr, 0.20 * W, 1.05 * H, 0.55 * H, -0.12, rng),
                                 palm(dr, 0.93 * W, 1.03 * H, 0.70 * H, -0.22, rng)))
    img = layer(img, hexc('#0a0716'), np.clip(mask, 0, 1))
    img = layer(img, hexc('#0a0716'), ridge(rng, 0.985, 0.03, 10, 4))
    return vignette(img, 0.25)


def sigiriya(rng):
    img = grad([(0, '#1b2350'), (0.35, '#6b4a8a'), (0.62, '#f09a6b'), (0.75, '#ffd39a'), (1, '#ffd39a')], Y)
    d = np.sqrt(((X - 0.3) * 1.78) ** 2 + (Y - 0.66) ** 2)
    img += (np.exp(-(d / 0.3) ** 2) * 0.3)[..., None] * hexc('#ffe2b0')
    def rock(dr):
        pts = [(0.46, 0.80), (0.48, 0.55), (0.50, 0.40), (0.53, 0.335), (0.57, 0.322), (0.66, 0.318),
               (0.71, 0.33), (0.735, 0.37), (0.75, 0.47), (0.77, 0.62), (0.80, 0.80)]
        dr.polygon([(x * W, y * H) for x, y in pts], fill=255)
    m = draw_mask(rock)
    m = smooth(0.42, 0.58, gaussian_filter(m, 18 * S))
    def crown(dr):
        for _ in range(70):
            x = rng.uniform(0.535, 0.705) * W
            y = rng.uniform(0.318, 0.335) * H
            rr = rng.uniform(8, 22) * S
            dr.ellipse([x - rr, y - rr * 0.8, x + rr, y + rr * 0.8], fill=255)
    m = np.maximum(m, draw_mask(crown) * smooth(0.5, 0.76, X) * (1 - smooth(0.70, 0.72, X)))
    face = grad([(0.3, '#4a2f3a'), (0.8, '#2b1a24')], Y) * (0.8 + 0.25 * smooth(0.48, 0.76, X))[..., None]
    img = img * (1 - m[..., None]) + face * m[..., None]
    mist = smooth(0.62, 0.78, Y) * (1 - smooth(0.78, 0.92, Y)) * 0.55
    img = img * (1 - mist[..., None]) + hexc('#f5c9a3') * mist[..., None]
    def trees(y0, y1, n, rmin, rmax):
        def f(dr):
            for _ in range(n):
                x = rng.uniform(-0.02, 1.02) * W
                y = rng.uniform(y0, y1) * H
                rr = rng.uniform(rmin, rmax) * S
                dr.ellipse([x - rr, y - rr * 0.75, x + rr, y + rr * 0.75], fill=255)
            dr.rectangle([0, y1 * H, W, H], fill=255)
        return f
    img = layer(img, hexc('#1d1420'), np.clip(draw_mask(trees(0.80, 0.86, 260, 30, 70)), 0, 1))
    img = layer(img, hexc('#0e0a12'), np.clip(draw_mask(trees(0.90, 0.95, 160, 50, 110)), 0, 1))
    return vignette(img, 0.25)


def monsoon(rng):
    img = grad([(0, '#1c2a3a'), (0.6, '#0f1a26'), (1, '#0a1119')], Y)
    acc = np.zeros((H // 4, W // 4, 3), np.float32)
    yy, xx = np.mgrid[0:H // 4, 0:W // 4].astype(np.float32)
    pal = [hexc(c) for c in ['#ffb547', '#ff6b4a', '#9ad0ff', '#ffe8c4']]
    for _ in range(45):
        r = rng.uniform(10, 40)
        cx, cy = rng.uniform(0, W // 4), (0.45 + 0.55 * rng.random()) * H // 4
        dd = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
        acc += smooth(r, r * 0.6, dd)[..., None] * pal[rng.integers(4)] * rng.uniform(0.1, 0.35)
    acc = np.stack([resize(gaussian_filter(acc[..., c], 3), W, H) for c in range(3)], -1)
    img = 1 - (1 - img) * (1 - np.clip(acc, 0, 1))
    def drops(dr):
        for _ in range(420):
            x, y = rng.uniform(0, W), rng.uniform(0, H)
            rr = rng.uniform(4, 18) * S
            dr.ellipse([x - rr, y - rr * 1.15, x + rr, y + rr * 1.15], fill=int(rng.uniform(120, 255)))
            if rng.random() < 0.25:
                dr.line([(x, y), (x + rng.uniform(-3, 3) * S, y - rng.uniform(40, 160) * S)], fill=90, width=max(1, int(rr * 0.5)))
    m = draw_mask(drops)
    hi = gaussian_filter(m, 2 * S)
    img = img * (1 - m[..., None] * 0.35) + (np.clip(m - np.roll(m, int(3 * S), 0), 0, 1) * 0.5 + hi * 0.08)[..., None] * hexc('#dfefff')
    return vignette(img, 0.35)


def paddy(rng):
    img = grad([(0, '#9cc7e6'), (0.3, '#e3eff2'), (1, '#e3eff2')], Y)
    img = layer(img, hexc('#7aa395'), ridge(rng, 0.34, 0.08, 3, 6))
    img = layer(img, hexc('#5d8f6e'), ridge(rng, 0.40, 0.05, 5, 6))
    def palms_far(dr):
        for _ in range(160):
            x = rng.uniform(0, 1) * W
            y = rng.uniform(0.405, 0.43) * H
            rr = rng.uniform(10, 26) * S
            dr.ellipse([x - rr, y - rr * 0.7, x + rr, y + rr * 0.7], fill=255)
    img = layer(img, hexc('#3f6b4c'), np.clip(draw_mask(palms_far), 0, 1))
    greens = ['#7cb342', '#8bc34a', '#689f38', '#9ccc65', '#558b2f']
    y = 0.42
    i = 0
    while y < 1.05:
        h = 0.035 + (y - 0.42) * 0.12
        edge = y + 0.03 * np.sin(X[0] * (2 + i % 3) * 1.3 + i * 1.7) + 0.012 * line1d(rng, 5, 3)
        m = smooth(edge[None, :] - 0.001, edge[None, :] + 0.001, Y)
        rows = 0.5 + 0.5 * np.sin((X - 0.5) * (300 + i * 20) / (0.2 + Y))
        col = hexc(greens[i % 5]) * (0.94 + 0.05 * rows[..., None] + 0.05 * fbm(rng, 30, 2)[..., None])
        water = smooth(edge[None, :] + 0.001, edge[None, :] + 0.004, Y) * (1 - smooth(edge[None, :] + 0.004, edge[None, :] + 0.007, Y))
        col = col * (1 - water[..., None]) + hexc('#cfe6ef') * water[..., None]
        img = img * (1 - m[..., None]) + col * m[..., None]
        y += h
        i += 1
    return vignette(img, 0.2)


def lagoon(rng):
    hz = 0.56
    sky = grad([(0, '#1e1446'), (0.3, '#5a2a7a'), (0.48, '#e0708a'), (0.56, '#ffb08a')], Y)
    refl = grad([(0, '#1e1446'), (0.3, '#5a2a7a'), (0.48, '#e0708a'), (0.56, '#ffb08a')], np.clip(2 * hz - Y, 0, 1))
    ripples = 0.5 + 0.5 * np.sin((Y - hz) * 1400 / np.maximum(Y - hz + 0.03, 0.03) ** 0.4 + fbm(rng, 8, 3) * 6)
    water = refl * (0.75 + 0.12 * ripples[..., None]) * 0.85
    img = np.where((Y < hz)[..., None], sky, water)
    shore = ridge(rng, hz + 0.002, 0.035, 25, 5, 0.001) * (Y < hz)
    img = layer(img, hexc('#140b22'), shore)
    sh = np.flip(shore, 0)
    shift = int((2 * hz - 1) * H)
    sh = np.roll(sh, shift, 0) * (Y > hz)
    img = layer(img, hexc('#140b22'), sh * 0.8)
    def boat(dr):
        bx, by = 0.62 * W, 0.64 * H
        dr.polygon([(bx - 120 * S, by), (bx + 120 * S, by), (bx + 90 * S, by + 18 * S), (bx - 95 * S, by + 18 * S)], fill=255)
        dr.line([(bx - 20 * S, by), (bx - 20 * S, by - 120 * S)], fill=255, width=int(4 * S))
        dr.line([(bx - 20 * S, by - 110 * S), (bx + 90 * S, by - 10 * S)], fill=255, width=int(3 * S))
    img = layer(img, hexc('#120a1e'), np.clip(draw_mask(boat), 0, 1))
    return vignette(img, 0.25)


ALL.update(teahills=teahills, coast=coast, sigiriya=sigiriya, monsoon=monsoon, paddy=paddy, lagoon=lagoon)

if __name__ == '__main__':
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    names = sys.argv[2:] or list(ALL)
    for i, n in enumerate(names):
        rng = np.random.default_rng(1000 + list(ALL).index(n))
        img = ALL[n](rng)
        img = np.clip(img, 0, 1) * 255 + rng.uniform(-0.6, 0.6, img.shape)  # dither: no colour banding
        im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
        im.save(os.path.join(out, 'wall_%s.jpg' % n), quality=92, optimize=True, progressive=False, subsampling=0)
        print(n, os.path.getsize(os.path.join(out, 'wall_%s.jpg' % n)) // 1024, 'KB')
