"""Shared low-poly model helpers (faces oriented away from a centre point, boxes, tubes, lathes) on one plain
swatch of the game's colour atlas. Written for this mod; see meshlib.py for the file format."""
import sys, os, math, struct
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import meshlib
from meshlib import quad, reset, verts, tris, pack_dir, half_bits, R
import numpy as np

# every face uses the atlas' uniform light swatch 'plain1' (constant colour and constant alpha), tinted by the palette
FLAT = 'plain1'
# styles (ttid, palette colour): 0 white, 4 brown, 9 orange, 11 tan, 12 grey, 13 light grey, 14 dark grey, 15 black
def S(c): return (5, c)
WHITE, BROWN, ORANGE, YELLOW, TAN, GREY, LGREY, DGREY, BLACK = S(0), S(4), S(9), S(10), S(11), S(12), S(13), S(14), S(15)
CYAN, BRIGHT, FBXBLUE = S(8), S(19), S(16)   # 19 = the palette's brightest (warm white) colour, used for glowing parts

def tri(p0, p1, p2, region, style):
    layer, x0, y0, x1, y1 = R[region]; ttid, ctid = style
    p = [np.array(q, float) for q in (p0, p1, p2)]
    n = np.cross(p[1] - p[0], p[2] - p[0]); ln = np.linalg.norm(n)
    if ln < 1e-9: return
    n /= ln
    t = p[1] - p[0]; t /= np.linalg.norm(t); b = np.cross(n, t)
    base = len(verts)
    for q, (s, tt) in zip(p, [(0, 0), (1, 0), (0.5, 1)]):
        u = (x0 + s * (x1 - x0)) / meshlib.ATLAS; v = 1.0 - (y1 - tt * (y1 - y0)) / meshlib.ATLAS
        verts.append(dict(pos=q, n=n, uv=(u, v), tile=ttid + ctid * 8, layer=layer, t=t, b=b))
    tris.append((base, base + 1, base + 2))

def face(pts, region, style, centre):
    """planar quad (4 points around the rim) facing away from centre"""
    p = [np.array(q, float) for q in pts]
    n = np.cross(p[1] - p[0], p[3] - p[0])
    if np.linalg.norm(n) < 1e-9: n = np.cross(p[2] - p[1], p[0] - p[1])
    if np.dot(n, np.mean(p, 0) - np.asarray(centre, float)) < 0: p = p[::-1]
    quad(*[tuple(q) for q in p], region, style)

def tface(pts, region, style, centre):
    p = [np.array(q, float) for q in pts]
    n = np.cross(p[1] - p[0], p[2] - p[0])
    if np.dot(n, np.mean(p, 0) - np.asarray(centre, float)) < 0: p = [p[0], p[2], p[1]]
    tri(*p, region, style)

def hexa(c, faces, ctr=None):
    """8-corner block: c = [b0,b1,b2,b3,t0,t1,t2,t3] (rims in the same order). faces = (region, style) for all
    sides or dict side -> (region, style); sides -y +y -z +x +z -x (index order as below)."""
    c = [np.array(q, float) for q in c]; ctr = np.mean(c, 0) if ctr is None else ctr
    sides = {'-y': (0, 1, 2, 3), '+y': (4, 5, 6, 7), '-z': (0, 1, 5, 4), '+x': (1, 2, 6, 5), '+z': (2, 3, 7, 6), '-x': (3, 0, 4, 7)}
    for s, idx in sides.items():
        rs = faces.get(s) if isinstance(faces, dict) else faces
        if rs is None: continue
        face([c[i] for i in idx], rs[0], rs[1], ctr)

def section(z, y0, y1, wb, wt):
    """cross-section rim at z: bottom width wb, top width wt (both full widths), from y0 to y1, as 4 points
    in the hexa order (-x bottom, +x bottom, +x top, -x top)"""
    return [(-wb / 2, y0, z), (wb / 2, y0, z), (wt / 2, y1, z), (-wt / 2, y1, z)]

def loft(secs, faces, cap_front=None, cap_back=None):
    """body along z from a list of sections (each: z, y0, y1, wb, wt). faces: dict 'side'/'top'/'bottom' -> style"""
    rims = [section(*s) for s in secs]
    ctr = np.mean([q for r in rims for q in r], 0)
    for a, b in zip(rims, rims[1:]):
        face([a[0], a[1], b[1], b[0]], *faces['bottom'], ctr)
        face([a[3], a[2], b[2], b[3]], *faces['top'], ctr)
        face([a[1], a[2], b[2], b[1]], *faces['side'], ctr)
        face([a[0], a[3], b[3], b[0]], *faces['side'], ctr)
    if cap_back: face(rims[0], *cap_back, ctr)
    if cap_front: face(rims[-1], *cap_front, ctr)

def bar(p0, p1, w, style, region=FLAT, w1=None):
    """square tube between two points (horns, tail), optionally tapered to w1"""
    p0 = np.array(p0, float); p1 = np.array(p1, float); d = p1 - p0; d /= np.linalg.norm(d)
    up = np.array([0, 1, 0.0]) if abs(d[1]) < 0.9 else np.array([1, 0, 0.0])
    a = np.cross(d, up); a /= np.linalg.norm(a); b = np.cross(d, a)
    h0 = w / 2; h1 = (w if w1 is None else w1) / 2
    c = [p0 - a * h0 - b * h0, p0 + a * h0 - b * h0, p0 + a * h0 + b * h0, p0 - a * h0 + b * h0]
    e = [p1 - a * h1 - b * h1, p1 + a * h1 - b * h1, p1 + a * h1 + b * h1, p1 - a * h1 + b * h1]
    ctr = (p0 + p1) / 2
    for i in range(4):
        face([c[i], c[(i + 1) % 4], e[(i + 1) % 4], e[i]], region, style, ctr)
    face(e, region, style, ctr); face(c, region, style, ctr)

def box(x0, x1, y0, y1, z0, z1, style, region=FLAT):
    hexa([(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1), (x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
         (region, style))

def lathe(profile, n, style, region=None, cx=0.0, cz=0.0, cap_top=True, cap_bottom=True):
    """surface of revolution around the Y axis: profile = [(radius, y), ...] from bottom to top, n segments"""
    region = region or FLAT
    rings = [[(cx + r * math.cos(2 * math.pi * k / n), y, cz + r * math.sin(2 * math.pi * k / n)) for k in range(n)] for r, y in profile]
    ctr = (cx, sum(y for _, y in profile) / len(profile), cz)
    for (ra, ya), (rb, yb), A, B in zip(profile, profile[1:], rings, rings[1:]):
        mid = (cx, (ya + yb) / 2, cz)
        for k in range(n):
            k2 = (k + 1) % n
            if ra < 1e-6:   tface([A[k], B[k], B[k2]], region, style, mid)
            elif rb < 1e-6: tface([A[k], A[k2], B[k]], region, style, mid)
            else:           face([A[k], A[k2], B[k2], B[k]], region, style, mid)
    if cap_bottom and profile[0][0] > 1e-6:
        for k in range(n): tface([rings[0][k], rings[0][(k + 1) % n], (cx, profile[0][1], cz)], region, style, (cx, profile[0][1] + 1, cz))
    if cap_top and profile[-1][0] > 1e-6:
        for k in range(n): tface([rings[-1][k], rings[-1][(k + 1) % n], (cx, profile[-1][1], cz)], region, style, (cx, profile[-1][1] - 1, cz))

def write(path):
    if not tris: raise SystemExit('empty model')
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

OUT = os.path.join(HERE, 'out')
def set_out(d):
    global OUT
    OUT = d; os.makedirs(OUT, exist_ok=True)
def save(name, colliders=None):
    assert len(verts) < 32000, name
    mn, mx = write(os.path.join(OUT, name + '.model'))
    if colliders is not None:
        with open(os.path.join(OUT, name + ".colliders"), "w") as f:
            f.write("# collision points (x y z); the game puts a sphere around each\n")
            f.writelines(f"{x} {y} {z}\n" for x, y, z in colliders)
    print(f'{name}: {len(verts)} vertices, {len(tris)} triangles, bounds {mn.round(2)} .. {mx.round(2)}')
    reset()

RED, BLUE = S(1), S(2)

def tube(p0, p1, r0, n, style, r1=None, cap0=True, cap1=True, region=FLAT):
    """cylinder / cone between two points, n sides"""
    p0 = np.array(p0, float); p1 = np.array(p1, float); d = p1 - p0; d /= np.linalg.norm(d)
    up = np.array([0, 1, 0.0]) if abs(d[1]) < 0.9 else np.array([1, 0, 0.0])
    a = np.cross(d, up); a /= np.linalg.norm(a); b = np.cross(d, a)
    r1 = r0 if r1 is None else r1
    A = [p0 + r0 * (math.cos(2 * math.pi * k / n) * a + math.sin(2 * math.pi * k / n) * b) for k in range(n)]
    B = [p1 + r1 * (math.cos(2 * math.pi * k / n) * a + math.sin(2 * math.pi * k / n) * b) for k in range(n)]
    mid = (p0 + p1) / 2
    for k in range(n):
        k2 = (k + 1) % n
        if r1 < 1e-6: tface([A[k], A[k2], p1], region, style, mid)
        else: face([A[k], A[k2], B[k2], B[k]], region, style, mid)
    if cap0:
        for k in range(n): tface([A[k], A[(k + 1) % n], p0], region, style, p0 + d)
    if cap1 and r1 > 1e-6:
        for k in range(n): tface([B[k], B[(k + 1) % n], p1], region, style, p1 - d)

def slab(pts, y0, y1, top, bottom, side, region=FLAT):
    """flat polygon (x, z points, convex, any winding) extruded from y0 to y1"""
    c = np.mean([(x, (y0 + y1) / 2, z) for x, z in pts], 0)
    n = len(pts)
    for k in range(1, n - 1):
        tface([(pts[0][0], y1, pts[0][1]), (pts[k][0], y1, pts[k][1]), (pts[k + 1][0], y1, pts[k + 1][1])], region, top, c)
        tface([(pts[0][0], y0, pts[0][1]), (pts[k][0], y0, pts[k][1]), (pts[k + 1][0], y0, pts[k + 1][1])], region, bottom, c)
    for k in range(n):
        (xa, za), (xb, zb) = pts[k], pts[(k + 1) % n]
        face([(xa, y0, za), (xb, y0, zb), (xb, y1, zb), (xa, y1, za)], region, side, c)
