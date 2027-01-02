"""Texturas de los efectos 3D del libro de Agua (corriente y celdas de espuma). Se repiten sin costuras.
Uso: python3 tools/gen_water_fx.py"""
import numpy as np
from PIL import Image
import os

OUT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'magiaclover', 'textures', 'fx')
N = 256
rng = np.random.default_rng(7)


def periodic_noise(sx, sy, seed):
    """Ruido periódico filtrando ruido blanco en frecuencia; sx/sy = anchura del filtro (mayor = más fino)."""
    r = np.random.default_rng(seed)
    w = r.standard_normal((N, N))
    F = np.fft.fft2(w)
    fx = np.fft.fftfreq(N)[None, :] * N
    fy = np.fft.fftfreq(N)[:, None] * N
    filt = np.exp(-(fx ** 2) / (2 * sx ** 2) - (fy ** 2) / (2 * sy ** 2))
    a = np.real(np.fft.ifft2(F * filt))
    a -= a.min()
    a /= a.max()
    return a


def smooth(x, a, b):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def lerp(c0, c1, t):
    c0 = np.asarray(c0, dtype=float)
    c1 = np.asarray(c1, dtype=float)
    return c0 + (c1 - c0) * np.asarray(t)[..., None]


def flow():
    # rayas largas a lo largo de V (eje y): mucha frecuencia en x, poca en y
    s1 = periodic_noise(9, 1.6, 1)
    s2 = periodic_noise(16, 2.5, 2)
    s3 = periodic_noise(5, 1.2, 3)
    warp = periodic_noise(2, 2, 4)
    # pequeña deformación horizontal para que las rayas ondulen
    yy, xx = np.mgrid[0:N, 0:N]
    shift = ((warp - 0.5) * 22).astype(int)
    s1 = s1[yy, (xx + shift) % N]
    s2 = s2[yy, (xx + shift) % N]
    body = 0.55 * s1 + 0.3 * s2 + 0.15 * s3
    deep = np.array([0.20, 0.50, 0.92])
    mid = np.array([0.42, 0.78, 1.0])
    foam = np.array([0.95, 0.99, 1.0])
    t = smooth(body, 0.35, 0.75)
    col = lerp(deep, mid, t)
    f = smooth(s2, 0.66, 0.82) * 0.9 + smooth(s1, 0.78, 0.9) * 0.6
    f = np.clip(f, 0, 1)
    col = lerp(col, foam, f)
    alpha = 0.50 + 0.22 * t + 0.28 * f
    img = np.dstack([col, np.clip(alpha, 0, 1)])
    return Image.fromarray((img * 255).astype(np.uint8), 'RGBA')


def cells():
    # celdas tipo Voronoi periódicas: borde de espuma y relleno de agua con nubes
    k = 7
    pts = rng.random((k * k, 2))
    gx, gy = np.meshgrid(np.arange(k), np.arange(k))
    pts = (np.stack([gx.ravel(), gy.ravel()], 1) + 0.15 + 0.7 * pts) / k
    yy, xx = np.mgrid[0:N, 0:N] / N
    d1 = np.full((N, N), 9.0)
    d2 = np.full((N, N), 9.0)
    for ox in (-1, 0, 1):
        for oy in (-1, 0, 1):
            for p in pts:
                dx = xx - (p[0] + ox)
                dy = yy - (p[1] + oy)
                d = np.sqrt(dx * dx + dy * dy)
                m = d < d1
                d2 = np.where(m, d1, np.minimum(d2, d))
                d1 = np.where(m, d, d1)
    edge = d2 - d1
    line = 1 - smooth(edge, 0.004, 0.028)
    cloud = periodic_noise(6, 6, 11)
    cloud2 = periodic_noise(14, 14, 12)
    inner = 0.6 * cloud + 0.4 * cloud2
    deep = np.array([0.18, 0.46, 0.88])
    mid = np.array([0.55, 0.82, 1.0])
    foam = np.array([0.97, 1.0, 1.0])
    col = lerp(deep, mid, smooth(inner, 0.3, 0.8))
    halo = np.clip(smooth(edge, 0.0, 0.09), 0, 1)
    col = lerp(col, foam, (1 - halo) * 0.35)
    col = lerp(col, foam, line)
    alpha = 0.32 + 0.22 * smooth(inner, 0.4, 0.85) + 0.3 * (1 - halo) + 0.5 * line
    img = np.dstack([col, np.clip(alpha, 0, 1)])
    return Image.fromarray((img * 255).astype(np.uint8), 'RGBA')


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    flow().save(os.path.join(OUT, 'water_flow.png'))
    cells().save(os.path.join(OUT, 'water_cells.png'))
    print('ok')
