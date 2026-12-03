package movementgear;

import com.badlogic.gdx.math.Vector3;

/**
 * Grappling hook. Press the key: the hook flies to what you look at (terrain, rock, any placed piece) within range
 * and reels you in. Press it again to let go and keep your swing; press Jump to let go with a hop; reaching the
 * anchor gives a small hop so you land on ledges. Blocked for half a second or held too long: it lets go.
 */
final class Grapple {
    private Grapple() {}

    enum State { NONE, FLYING, ATTACHED, MISSED }
    static State state = State.NONE;
    static final Vector3 anchor = new Vector3();     // world
    static final Vector3 tip = new Vector3();        // where the hook is drawn (world)
    private static final Vector3 from = new Vector3(), dir = new Vector3(), tmp = new Vector3();
    private static float flight, flightTime, pull, lastDist, stuck;
    private static final float HOOK_SPEED = 160f;

    static boolean busy() { return state != State.NONE; }
    static boolean pulling() { return state == State.ATTACHED; }

    static void fire(net.osaris.alchemist.c.x p) {
        if (state == State.ATTACHED || state == State.FLYING) { release(p, false); return; }
        GameBridge.eye(from);
        dir.set(GameBridge.camera().direction).nor();
        if (!GameBridge.firstPerson()) from.mulAdd(dir, 1.5f);
        float d = Ray.cast(from, dir, Config.grappleRange, Config.grappleRange);
        Sounds.play(Sounds.FIRE, 0.8f);
        tip.set(from);
        flight = 0f;
        if (d < 0f) {
            anchor.set(from).mulAdd(dir, Config.grappleRange);
            flightTime = Config.grappleRange / HOOK_SPEED;
            state = State.MISSED;
            Hud.toast("No anchor point in range (" + Math.round(Config.grappleRange) + " m)");
            return;
        }
        anchor.set(Ray.HIT);
        flightTime = d / HOOK_SPEED;
        state = State.FLYING;
    }

    static void release(net.osaris.alchemist.c.x p, boolean hop) {
        if (state == State.ATTACHED && p != null) {
            if (hop) p.al.y = Math.max(p.al.y, 0f) + 9f;
            Momentum.carry(p.al.x, p.al.z, 2.5f);
            Sounds.play(Sounds.RELEASE, 0.6f);
        }
        state = State.NONE;
        Sounds.reel(0f);
    }

    static void cancel() { state = State.NONE; Sounds.reel(0f); }

    static void frame(net.osaris.alchemist.c.x p, float dt) {
        switch (state) {
            case MISSED: {
                flight += dt;
                float f = flight / flightTime;                 // out and back again
                float k = f <= 1f ? f : 2f - f;
                if (k <= 0f) { state = State.NONE; return; }
                GameBridge.eye(from);
                tip.set(from).lerp(anchor, k);
                return;
            }
            case FLYING: {
                flight += dt;
                GameBridge.eye(from);
                float k = Math.min(1f, flight / Math.max(0.001f, flightTime));
                tip.set(from).lerp(anchor, k);
                if (k >= 1f) {
                    state = State.ATTACHED; pull = 0f; stuck = 0f; lastDist = Float.NaN;
                    tip.set(anchor);
                    Sounds.play(Sounds.ATTACH, 0.9f);
                    Momentum.stop();
                }
                return;
            }
            case ATTACHED: {
                pull += dt;
                tmp.set(anchor).sub(p.ak.x, p.ak.y + 1.1f, p.ak.z);
                float d = tmp.len();
                if (d < 1.4f) {                                   // arrived: hop over the edge
                    p.al.y = Math.max(p.al.y, 7f);
                    Momentum.carry(tmp.x * 2f, tmp.z * 2f, 0.6f);
                    state = State.NONE; Sounds.reel(0f); Sounds.play(Sounds.RELEASE, 0.5f);
                    return;
                }
                float speed = Math.min(Config.grappleSpeed, 6f + pull * 45f);
                speed = Math.min(speed, 4f + d * 5f);
                if (!Float.isNaN(lastDist) && lastDist - d < speed * dt * 0.2f) stuck += dt; else stuck = 0f;
                lastDist = d;
                if (stuck > 0.5f || pull > Config.grappleMaxTime) {
                    release(p, false);
                    Hud.toast(stuck > 0.5f ? "Grapple: path blocked" : "Grapple released");
                    return;
                }
                tmp.scl(speed / d);
                if (p.ap) p.ak.y += 0.05f;                        // lift off the ground
                p.al.set(tmp.x, tmp.y + 35f * dt, tmp.z);          // + gravity of this frame (applied by the game)
                p.ap = false;
                Sounds.reel(0.45f);
                return;
            }
            default:
        }
    }
}
