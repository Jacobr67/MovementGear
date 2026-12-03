package movementgear;

import com.badlogic.gdx.math.Vector3;

/**
 * Rangefinder (while the Rangefinder item is in your hand): what the crosshair points at, measured from your eyes.
 * Distance, height difference to your feet and horizontal distance, updated ten times a second; click to mark a
 * measurement (on screen and in the chat). Also used (cheaply) for the grapple's "in range" mark while you hold
 * the Grappling Hook.
 */
final class Rangefinder {
    private Rangefinder() {}

    static float dist = -1f, rise, flat;
    private static boolean loggedFirst, loggedMiss;
    private static float missTime;
    static boolean piece, inGrapple;
    private static float timer;
    private static final Vector3 o = new Vector3(), d = new Vector3();

    static void frame(net.osaris.alchemist.c.x p, float dt) {
        boolean wantRange = MovementMod.holdRange;
        boolean wantAim = MovementMod.holdHook && !Grapple.busy();
        if (!wantRange && !wantAim) { dist = -1f; return; }
        if ((timer -= dt) > 0f) return;
        timer = 0.1f;
        if (GameBridge.camera() == null) { dist = -1f; return; }
        GameBridge.eye(o);
        d.set(GameBridge.camera().direction).nor();
        if (!GameBridge.firstPerson()) o.mulAdd(d, 1.5f);
        float max = wantRange ? Config.rangeMax : Config.grappleRange;
        dist = Ray.cast(o, d, max, Math.min(max, 250f));
        piece = Ray.onPiece;
        inGrapple = dist >= 0f && dist <= Config.grappleRange;
        if (dist >= 0f) {
            rise = Ray.HIT.y - p.ak.y;
            float dx = Ray.HIT.x - p.ak.x, dz = Ray.HIT.z - p.ak.z;
            flat = (float) Math.sqrt(dx * dx + dz * dz);
        }
        if (wantRange) {                                      // one line in the log, so a dead readout is never silent
            if (dist >= 0f && !loggedFirst) {
                loggedFirst = true;
                edenmod.api.ModApi.log(MovementMod.ID, "rangefinder: first reading " + Math.round(dist) + " m (" + (piece ? "piece" : "terrain") + ")");
            }
            missTime = dist < 0f ? missTime + 0.1f : 0f;
            if (missTime > 5f && !loggedMiss && !loggedFirst) {
                loggedMiss = true;
                edenmod.api.ModApi.warn(MovementMod.ID, "rangefinder: no hit for 5 s (eye " + o + ", direction " + d + ", ground below "
                        + GameBridge.ground(o.x, o.y + 1f, o.z) + ")");
            }
        }
    }

    /** click: show the measurement and put it in the chat */
    static void mark(net.osaris.alchemist.c.x p) {
        timer = 0f;
        frame(p, 0.2f);
        Sounds.play(Sounds.PING, 0.5f);
        if (dist < 0f) { Hud.toast("Rangefinder: no target within " + Math.round(Config.rangeMax) + " m"); return; }
        String m = "Rangefinder: " + Hud.fmt(dist) + " m to the " + (piece ? "piece" : "ground") + ", " + (rise >= 0f ? "up " : "down ")
                + Hud.fmt(Math.abs(rise)) + " m, " + Hud.fmt(flat) + " m across";
        Hud.toast(m);
        GameBridge.say(m);
    }
}
