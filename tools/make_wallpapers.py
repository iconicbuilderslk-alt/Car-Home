"""Paints Car Home's wallpapers at 1920x1080. Usage: python3 gen.py OUTDIR [name ...]"""
import os
import sys
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter

W, H = 1920, 1080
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
    glow = gaussian_filter(lines, 3)
    img += (lines * 0.9 + glow * 1.2)[..., None] * hexc('#e040fb')
    return vignette(img, 0.3)


def carbon(rng):
    s = 26.0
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
        r = rng.uniform(10, 60)
        cx, cy = rng.uniform(0, W // 2), (0.35 + 0.65 * rng.random() ** 0.7) * H // 2
        d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
        disc = smooth(r, r - 2.5, d) * (0.6 + 0.4 * smooth(r * 0.2, r, d))
        acc += disc[..., None] * pal[rng.integers(len(pal))] * rng.uniform(0.10, 0.40)
    acc = np.stack([resize(gaussian_filter(acc[..., c], 1.5), W, H) for c in range(3)], -1)
    img = 1 - (1 - img) * (1 - np.clip(acc, 0, 1))
    return vignette(img, 0.35)


def ocean(rng):
    img = grad([(0, '#0e5a8a'), (0.35, '#073b63'), (1, '#020c1c')], Y)
    rays = fbm(rng, 2, 4, aspect=(10, 0.3))
    ang = (X - 0.5) - (Y * 0.35) * (X - 0.5)
    ray = resize(rays[0:1, :], W, 1)[0]
    raymap = np.interp((ang + 0.6) / 1.2, np.linspace(0, 1, W), ray)
    img += ((raymap ** 3) * np.exp(-Y * 2.5) * 0.5)[..., None] * hexc('#7fd3ff')
    caust = gaussian_filter(np.abs(fbm(rng, 14, 2) - 0.5) * 2, 3)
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
    img += (acc * 0.10 + gaussian_filter(acc, 2) * 0.05)[..., None] * hexc('#c9d2e0')
    img += (accent * 0.6 + gaussian_filter(accent, 4) * 0.6)[..., None] * hexc('#38bdf8')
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
    img += (red + gaussian_filter(red, 6) * 2.0)[..., None] * hexc('#ff3b30')
    img += (white + gaussian_filter(white, 6) * 2.0)[..., None] * hexc('#ffe9c2')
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
        rx, ry = rng.uniform(80, 300), rng.uniform(30, 120)
        a = rng.uniform(0, 3.14)
        dx, dy = xx - cx, yy - cy
        u = (dx * np.cos(a) + dy * np.sin(a)) / rx
        v = (-dx * np.sin(a) + dy * np.cos(a)) / ry
        m = smooth(1.0, 0.92, np.sqrt(u * u + v * v)) * (0.6 + 0.4 * smooth(0.0, 1.0, u + 1) )
        acc += m[..., None] * hexc(['#7dd3fc', '#a5b4fc', '#67e8f9', '#e0f2fe'][rng.integers(4)]) * rng.uniform(0.06, 0.16)
    acc = np.stack([resize(gaussian_filter(acc[..., c], 2.5), W, H) for c in range(3)], -1)
    img = img + acc
    return vignette(img, 0.3)


ALL = dict(aurora=aurora, sunset=sunset, neon=neon, carbon=carbon, city=city, ocean=ocean,
           graphite=graphite, hills=hills, trails=trails, galaxy=galaxy, dunes=dunes, glacier=glacier)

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
