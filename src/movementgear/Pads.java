package movementgear;

import com.badlogic.gdx.math.Matrix4;
import edenmod.api.ModApi;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Jump Pad piece (behaviour 35, forwarded by the loader).
 * Power level 1 Low / 2 Medium / 3 High is kept in the main sub-part's saved state value (dB.m), so the game saves
 * it with the world. A new pad has 0 there = Medium. Use cycles the level. Like the Showcase devices, a use reaches
 * the mod once for the local server copy and once for the client copy, so a use counts once per pad within 0.35 s.
 */
final class Pads {
    private Pads() {}
    static final String[] LEVEL = {"Medium", "Low", "Medium", "High"};

    private static final Map<Long, Long> LAST_USE = new ConcurrentHashMap<>();
    private static final Map<Long, Integer> LEVELS = new ConcurrentHashMap<>();
    private static final Map<Long, Float> POP = new ConcurrentHashMap<>();
    private static final Map<net.osaris.alchemist.d.c, Boolean> COPIES = new java.util.WeakHashMap<>();
    private static float cooldown;

    static int level(net.osaris.alchemist.d.c c) {
        Integer l = LEVELS.get(c.A);
        if (l != null) return l;
        int m = c.dB == null ? 0 : Math.round(c.dB.m);
        return m >= 1 && m <= 3 ? m : 2;
    }

    static float power(int level) { return level == 1 ? Config.padLow : level == 3 ? Config.padHigh : Config.padMedium; }

    // ------------------------------------------------------------------ onPieceUse
    static boolean onUse(Object part) {
        net.osaris.alchemist.d.c c = GameBridge.pieceOf(part);
        if (!GameBridge.isPad(c)) return false;
        long now = System.nanoTime();
        Long last = LAST_USE.get(c.A);
        if (last != null && now - last < 350_000_000L) return true;
        LAST_USE.put(c.A, now);
        if (!ModApi.isOn(MovementMod.ID)) { GameBridge.say("Movement Gear is switched off in the mod menu (F8 or /mods)"); return true; }
        int l = level(c) % 3 + 1;
        set(c, l);
        Sounds.play(Sounds.CLICK, 0.7f);
        Hud.toast("Jump Pad: " + LEVEL[l] + " power");
        if (Config.chatMessages) GameBridge.say("Jump Pad: " + LEVEL[l] + " power");
        return true;
    }

    private static void set(net.osaris.alchemist.d.c c, int l) {
        LEVELS.put(c.A, l);
        for (net.osaris.alchemist.d.c o : new java.util.ArrayList<>(COPIES.keySet()))
            if (o != null && o.A == c.A && o.dB != null) o.dB.m = l;
        if (c.dB != null) c.dB.m = l;
    }

    // ------------------------------------------------------------------ onPieceUpdate
    static void tick(Object part) {
        net.osaris.alchemist.d.c c = GameBridge.pieceOf(part);
        if (!GameBridge.isPad(c)) return;
        if (c.dL != null) c.dL.setZero();                    // behaviour 35 would lift the piece like an elevator
        GameBridge.remember(c);
        if (c.A <= 0L || c.dB == null) return;
        COPIES.put(c, Boolean.TRUE);
        Integer l = LEVELS.get(c.A);
        if (l == null) { int m = Math.round(c.dB.m); LEVELS.put(c.A, m >= 1 && m <= 3 ? m : 2); }
        else c.dB.m = l;
    }

    // ------------------------------------------------------------------ onFrame: launch
    static void frame(net.osaris.alchemist.c.x p, float dt) {
        for (Map.Entry<Long, Float> e : POP.entrySet()) { float v = e.getValue() - dt; if (v <= 0f) POP.remove(e.getKey()); else e.setValue(v); }
        if ((cooldown -= dt) > 0f || p.al.y > 1f || Grapple.pulling()) return;
        for (net.osaris.alchemist.d.c c : GameBridge.padsNear(p.ak.x, p.ak.z, 3f)) {
            float[] l = GameBridge.toLocal(c, p.ak.x - c.ak.x, p.ak.z - c.ak.z);
            float dy = p.ak.y - c.ak.y;
            if (Math.abs(l[0]) > 0.95f || Math.abs(l[1]) > 0.95f || dy < -0.3f || dy > 0.8f) continue;
            launch(p, c);
            return;
        }
    }

    private static void launch(net.osaris.alchemist.c.x p, net.osaris.alchemist.d.c c) {
        int lv = level(c);
        float up = power(lv);
        float fwd = Config.padForward * up / Math.max(1f, Config.padMedium);
        p.ak.y += 0.1f;
        p.al.y = up;
        p.ap = false;
        Momentum.carry(p.al.x * 0.5f + c.at.x * fwd, p.al.z * 0.5f + c.at.z * fwd, 3f);
        POP.put(c.A, 0.45f);
        cooldown = 0.6f;
        Glider.stop();
        Sounds.play(Sounds.PAD, 0.6f + 0.15f * lv);
    }

    // ------------------------------------------------------------------ onPieceMatrix: top plate pops up
    static void matrix(Object partObj, Object matrixObj) {
        if (!(partObj instanceof net.osaris.alchemist.e.a_K)) return;
        net.osaris.alchemist.e.a_K part = (net.osaris.alchemist.e.a_K) partObj;
        net.osaris.alchemist.d.c c = part.a;
        if (c == null || part.h == null || part == c.dB || part.h.partUid != Pieces.PAD_TOP || !GameBridge.isPad(c)) return;
        Float t = POP.get(c.A);
        if (t == null) return;
        float f = 1f - t / 0.45f;                            // 0 -> 1 over the pop
        float y = f < 0.15f ? f / 0.15f : (1f - f) / 0.85f;  // fast up, slow settle
        ((Matrix4) matrixObj).translate(0f, 0.22f * y * y, 0f);
    }

    static int known() { return LEVELS.size(); }
}
