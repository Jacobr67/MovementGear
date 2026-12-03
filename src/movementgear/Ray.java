package movementgear;

import com.badlogic.gdx.math.Vector3;

/** Line of sight from the eye: terrain / blocks (marched with getHauteurAt, then refined) and placed pieces. */
final class Ray {
    private Ray() {}

    static final Vector3 HIT = new Vector3();
    static boolean onPiece;

    private static final Vector3 P = new Vector3();

    /** distance to the first thing hit (point in HIT), or -1 when nothing within max */
    static float cast(Vector3 o, Vector3 dir, float max, float pieceMax) {
        float t = terrain(o, dir, max);
        float pm = Math.min(pieceMax, t < 0f ? max : t);
        float pd = GameBridge.pieceHit(o, dir, pm, P);
        if (pd >= 0f && (t < 0f || pd <= t)) { HIT.set(P); onPiece = true; return pd; }
        onPiece = false;
        if (t >= 0f) HIT.set(o).mulAdd(dir, t);
        return t;
    }

    static float terrain(Vector3 o, Vector3 d, float max) {
        float prev = 0f, t = 0.25f;
        while (t <= max) {
            if (below(o, d, t)) {
                float a = prev, b = t;                       // refine between the last free point and this one
                for (int i = 0; i < 12; i++) { float m = (a + b) * 0.5f; if (below(o, d, m)) b = m; else a = m; }
                return b;
            }
            prev = t;
            t += t < 20f ? 0.25f : t < 100f ? 0.6f : t < 300f ? 1.5f : 3f;
        }
        return -1f;
    }

    private static boolean below(Vector3 o, Vector3 d, float t) {
        float x = o.x + d.x * t, y = o.y + d.y * t, z = o.z + d.z * t;
        float g = GameBridge.ground(x, y + 0.5f, z);
        return !Float.isNaN(g) && y <= g;
    }
}
