"""Movement Gear: original 3D models, written in the game's compiled model format (see meshlib.py).

Jump Pad: a 2 x 2 m launch plate. The base frame and the side lights stay still; the top plate (separate model,
a child sub-part) is pushed up by the code for a moment when it launches you (onPieceMatrix).
Units: metres, Y up, origin on the ground, local +Z = the pad's front (launch direction).
Faces only use regions of the game's own texture atlas (sampled at runtime); nothing from the game is copied.

Usage: python3 models/gen_models.py <output folder>     (Python 3 + numpy)
"""
import sys, os, math, struct
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import meshlib
from meshlib import quad, allf, reset, verts, tris, pack_dir, half_bits, R, PANEL, METAL, ACCENT, YELLOW, DARK
import numpy as np

WHITE = (5, 0); AMBER = (5, 10); GREY = (5, 12); DGREY = (6, 14); BLACK = (6, 15)

def box(x0, x1, y0, y1, z0, z1, faces):
    meshlib.box(min(x0, x1), max(x0, x1), min(y0, y1), max(y0, y1), min(z0, z1), max(z0, z1), faces)

def tri(p0, p1, p2, region, style):
    layer, x0, y0, x1, y1 = R[region]; ttid, ctid = style
    p = [np.array(q, float) for q in (p0, p1, p2)]
    n = np.cross(p[1] - p[0], p[2] - p[0]); n /= np.linalg.norm(n)
    t = p[1] - p[0]; t /= np.linalg.norm(t); b = np.cross(n, t)
    base = len(verts)
    for q, (s, tt) in zip(p, [(0, 0), (1, 0), (0.5, 1)]):
        u = (x0 + s * (x1 - x0)) / meshlib.ATLAS; v = 1.0 - (y1 - tt * (y1 - y0)) / meshlib.ATLAS
        verts.append(dict(pos=q, n=n, uv=(u, v), tile=ttid + ctid * 8, layer=layer, t=t, b=b))
    tris.append((base, base + 1, base + 2))

def write(path):
    pos = np.array([v['pos'] for v in verts]); mn = pos.min(0); mx = pos.max(0)
    out = bytearray()
    out += struct.pack('>b', 2)
    out += struct.pack('>4i', len(verts), len(tris), 0, 0)
    out += struct.pack('>3f', *mn) + struct.pack('>3f', *mx)
    out += struct.pack('>4i', 0, 0, 0, 0)
    out += struct.pack('>16f', *[1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1])
    for v in verts:
        out += struct.pack('>3f', *v['pos'])
        out += struct.pack('>I', pack_dir(v['n']))
        out += struct.pack('>I', half_bits(v['uv'][0]) | half_bits(v['uv'][1]) << 16)
        out += struct.pack('>I', (v['tile'] & 0xFF) | 255 << 8 | (v['layer'] & 0xFF) << 16 | 255 << 24)
        out += struct.pack('>I', pack_dir(v['t']))
        out += struct.pack('>I', pack_dir(v['b']))
    for a, b, c in tris: out += struct.pack('>3h', a, b, c)
    open(path, 'wb').write(out)
    return mn, mx

OUT = sys.argv[1] if len(sys.argv) > 1 else os.path.join(HERE, 'out')
os.makedirs(OUT, exist_ok=True)
def save(name, colliders=None):
    mn, mx = write(os.path.join(OUT, name + '.model'))
    if colliders is not None:
        with open(os.path.join(OUT, name + '.colliders'), 'w') as f:
            f.write('# collision points (x y z); the game puts a sphere around each\n')
            f.writelines(f'{x} {y} {z}\n' for x, y, z in colliders)
    print(f'{name}: {len(verts)} vertices, {len(tris)} triangles, bounds {mn.round(2)} .. {mx.round(2)}')
    reset()

reset()
# ================================================================== Jump Pad base (frame, corner lights, chevrons)
H = 0.10                       # frame height: low, so you simply walk onto it
box(-1.0, 1.0, 0.0, 0.04, -1.0, 1.0, allf('wall5', DGREY))                           # ground plate
for s in (-1, 1):                                                                       # frame rails
    box(s * 1.0, s * 0.86, 0.0, H, -1.0, 1.0, allf('strip', METAL))
    box(-0.86, 0.86, 0.0, H, s * 1.0, s * 0.86, allf('strip', METAL))
for sx in (-1, 1):                                                                      # corner light blocks
    for sz in (-1, 1):
        box(sx * 0.98, sx * 0.84, H, H + 0.05, sz * 0.98, sz * 0.84, allf('strip', AMBER))
# hazard band along the front edge (launch side)
box(-0.80, 0.80, H, H + 0.005, 0.90, 0.98, {'+y': ('caution2', (0, 0))})
save('MgJumpPadBase', colliders=[(-0.8, 0.05, -0.8), (0.8, 0.05, -0.8), (-0.8, 0.05, 0.8), (0.8, 0.05, 0.8)])

# ================================================================== Jump Pad top plate (moves up on launch)
T = 0.035
box(-0.84, 0.84, 0.0, T, -0.84, 0.84, allf('vent5', DGREY, skip=('-y',)))
# three chevrons pointing to the front (+Z) in the building colour
for k, z in enumerate((-0.45, 0.0, 0.45)):
    w = 0.10
    for side in (-1, 1):
        x0 = 0.0; x1 = side * 0.55
        # a slanted bar from the tip (0, z+0.22) back to (±0.55, z-0.18)
        p_tip = np.array([0.0, z + 0.22]); p_end = np.array([side * 0.55, z - 0.18])
        d = p_end - p_tip; d /= np.linalg.norm(d); nrm = np.array([-d[1], d[0]]) * w / 2
        a = p_tip + nrm; b = p_tip - nrm; c = p_end - nrm; e = p_end + nrm
        y = T + 0.004
        pts = [(a[0], y, a[1]), (b[0], y, b[1]), (c[0], y, c[1]), (e[0], y, e[1])]
        # CCW seen from above (+Y)
        v0, v1, v2, v3 = [np.array(q) for q in pts]
        if np.cross(v1 - v0, v3 - v0)[1] < 0: pts = pts[::-1]
        quad(*pts, 'strip', ACCENT)
save('MgJumpPadTop')
