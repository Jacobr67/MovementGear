package movementgear;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Vector3;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * ALL use of the game's own (obfuscated) classes in one place. Names are for game build be41d0ea... and are
 * re-checked offline by tools/CheckRefs.java at build time.
 *
 *   net.osaris.alchemist.u.Z   local player (c.x): .ak feet position, .al velocity (m/s), .ap on ground, .cz swimming,
 *                              .f_() vehicle or seat (null on foot), .aA its world, .bz build state, .aZ removed, .bY chat
 *   net.osaris.alchemist.u.F   floating-origin offset: render position = world position + F
 *   net.osaris.alchemist.l.e   main camera   l.x  effective view mode (0 = first person)   l.B  free flight (creative)
 *   net.osaris.alchemist.l.G   HUD visible   l.aE  chat line open
 *   world.ae.getHauteurAt(x, yFrom, z)   top surface (terrain, blocks) below yFrom
 *   world.ae.getCollisionChunk(x, z)     32 m collision chunk (world.r): .aY / .bf = entities in it
 *   d.c   a placed piece: .a(origin, dir, out, 0) = the game's own ray test (world space, same as its pick ray)
 *         .A id  .ak position  .at front  .dr descriptor (.uid)  .dB main sub-part (.m saved state)  .dL elevator lift
 *   e.a   a sub-part ("e.a_K" while compiling): .a its piece  .h descriptor part (.partUid)
 *   Gravity on the player: 35 m/s^2 (c.be.ar). Normal jump: 12.5 m/s. Run: 11.5 m/s.
 */
final class GameBridge {
    private GameBridge() {}

    static net.osaris.alchemist.c.x player() {
        net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
        return p == null || p.aZ ? null : p;
    }

    static boolean inWorld() {
        return net.osaris.alchemist.u.fT != null && player() != null && net.osaris.alchemist.l.e != null;
    }

    static PerspectiveCamera camera() { return net.osaris.alchemist.l.e; }
    static Vector3 origin() { Vector3 f = net.osaris.alchemist.u.F; return f == null ? Vector3.Zero : f; }
    static boolean hud() { return net.osaris.alchemist.l.G; }
    static boolean typing() { return net.osaris.alchemist.l.aE; }
    static boolean firstPerson() { return net.osaris.alchemist.l.x == 0; }

    /** in a vehicle or seat, in free flight, or swimming: movement gear does nothing */
    static boolean busy(net.osaris.alchemist.c.x p) {
        try { return p.f_() != null || net.osaris.alchemist.l.B || p.cz; } catch (Throwable t) { return true; }
    }

    /** camera position in WORLD space */
    static Vector3 eye(Vector3 out) {
        PerspectiveCamera c = camera();
        return out.set(c.position).sub(origin());
    }

    /** top surface below (x, yFrom, z); NaN when unknown (not loaded) */
    static float ground(float x, float yFrom, float z) {
        try {
            net.osaris.alchemist.world.ae w = net.osaris.alchemist.u.fT;
            if (w == null) return Float.NaN;
            float g = w.getHauteurAt(x, yFrom, z);
            return Float.isNaN(g) || g < -10000f || g > 100000f ? Float.NaN : g;
        } catch (Throwable t) { return Float.NaN; }
    }

    // ------------------------------------------------------------------ placed pieces
    private static final Map<net.osaris.alchemist.d.c, Boolean> SEEN = new WeakHashMap<>();

    static net.osaris.alchemist.d.c pieceOf(Object part) {
        return part instanceof net.osaris.alchemist.e.a_K ? ((net.osaris.alchemist.e.a_K) part).a : null;
    }

    static boolean isPad(Object e) {
        if (!(e instanceof net.osaris.alchemist.d.c)) return false;
        net.osaris.alchemist.d.c c = (net.osaris.alchemist.d.c) e;
        return c.dr != null && Pieces.isPad(c.dr.uid);
    }

    static void remember(net.osaris.alchemist.d.c c) { if (placed(c)) SEEN.put(c, Boolean.TRUE); }

    static boolean placed(net.osaris.alchemist.d.c c) {
        net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
        return c != null && !c.aZ && (p == null || p.aA == null || c.aA == null || c.aA == p.aA)
                && (p == null || p.bz == null || p.bz.eu != c);
    }

    private static List<net.osaris.alchemist.world.r> chunksAround(float x, float z, float step, List<net.osaris.alchemist.world.r> out, Map<Object, Boolean> dup) {
        net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
        if (p == null || p.aA == null) return out;
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
            try {
                net.osaris.alchemist.world.r r = p.aA.getCollisionChunk(x + i * step, z + j * step);
                if (r != null && r != net.osaris.alchemist.world.ae.EMPTY && dup.put(r, Boolean.TRUE) == null) out.add(r);
            } catch (Throwable ignored) {}
        }
        return out;
    }

    /** our jump pads within radius of (x, z) */
    static List<net.osaris.alchemist.d.c> padsNear(float x, float z, float radius) {
        List<net.osaris.alchemist.d.c> out = new ArrayList<>();
        Map<Object, Boolean> dup = new IdentityHashMap<>();
        for (net.osaris.alchemist.world.r r : chunksAround(x, z, 4f, new ArrayList<>(), new IdentityHashMap<>())) {
            java.util.Set<net.osaris.alchemist.c.be> set = r.aY;
            if (set == null) continue;
            synchronized (set) {
                for (net.osaris.alchemist.c.be e : set) {
                    if (!isPad(e) || dup.put(e, Boolean.TRUE) != null) continue;
                    net.osaris.alchemist.d.c c = (net.osaris.alchemist.d.c) e;
                    if (placed(c) && Math.abs(c.ak.x - x) < radius && Math.abs(c.ak.z - z) < radius) out.add(c);
                }
            }
        }
        for (net.osaris.alchemist.d.c c : new ArrayList<>(SEEN.keySet()))
            if (dup.put(c, Boolean.TRUE) == null && placed(c) && Math.abs(c.ak.x - x) < radius && Math.abs(c.ak.z - z) < radius) out.add(c);
        return out;
    }

    /** piece-local (x, z) of a world offset: local +Z = the piece's front */
    static float[] toLocal(net.osaris.alchemist.d.c c, float dx, float dz) { return new float[]{dx * c.at.z - dz * c.at.x, dx * c.at.x + dz * c.at.z}; }

    private static final Vector3 TMP = new Vector3();

    /**
     * Nearest placed piece hit by the ray (world space, dir normalised) within max metres, using the game's own
     * per-piece ray test. Returns the distance (hit point in out) or -1.
     */
    static float pieceHit(Vector3 o, Vector3 dir, float max, Vector3 out) {
        net.osaris.alchemist.c.x p = player();
        if (p == null || p.aA == null || max <= 0f) return -1f;
        List<net.osaris.alchemist.world.r> chunks = new ArrayList<>();
        Map<Object, Boolean> dupC = new IdentityHashMap<>();
        for (float t = 0f; t <= max + 8f; t += 8f) chunksAround(o.x + dir.x * Math.min(t, max), o.z + dir.z * Math.min(t, max), 8f, chunks, dupC);
        Map<Object, Boolean> dup = new IdentityHashMap<>();
        float best = -1f;
        net.osaris.alchemist.c.be ghost = p.bz == null ? null : p.bz.eu;
        for (net.osaris.alchemist.world.r r : chunks) {
            for (int k = 0; k < 2; k++) {
                java.util.Set<net.osaris.alchemist.c.be> set = k == 0 ? r.aY : r.bf;
                if (set == null) continue;
                synchronized (set) {
                    for (net.osaris.alchemist.c.be e : set) {
                        if (!(e instanceof net.osaris.alchemist.d.c) || e.aZ || e == ghost || dup.put(e, Boolean.TRUE) != null) continue;
                        if (e.ak.dst2(o) > (max + 30f) * (max + 30f)) continue;
                        float ex = e.ak.x - o.x, ey = e.ak.y - o.y, ez = e.ak.z - o.z;      // cheap test first:
                        float along = ex * dir.x + ey * dir.y + ez * dir.z;                 // piece centre near the ray?
                        if (along < -20f || ex * ex + ey * ey + ez * ez - along * along > 400f) continue;
                        try {
                            if (((net.osaris.alchemist.d.c) e).a(o, dir, TMP, 0) == null) continue;
                        } catch (Throwable t) { continue; }
                        float d = TMP.dst(o);
                        if (d > max || (TMP.x - o.x) * dir.x + (TMP.y - o.y) * dir.y + (TMP.z - o.z) * dir.z < 0f) continue;
                        if (best < 0f || d < best) { best = d; out.set(TMP); }
                    }
                }
            }
        }
        return best;
    }

    static void say(String msg) {
        try {
            net.osaris.alchemist.c.x p = net.osaris.alchemist.u.Z;
            if (p != null && p.bY != null) p.bY.message(msg); else net.osaris.alchemist.i.g.e(msg);
        } catch (Throwable ignored) {}
    }

    static boolean soundOn() { try { return net.osaris.alchemist.aj.A; } catch (Throwable t) { return true; } }
    static float soundVolume() { try { return net.osaris.alchemist.aj.a; } catch (Throwable t) { return 1f; } }
}
