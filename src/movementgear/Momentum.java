package movementgear;

/**
 * Keeps horizontal speed in the air. The game's own air control pulls the player's horizontal velocity towards the
 * movement keys (towards zero with no keys) at about 2/s, which would eat a grapple swing or a pad launch in a
 * second. While a carry is active, each frame starts from the carried velocity; half of whatever the game changed
 * since the last frame is kept, so the movement keys still steer.
 */
final class Momentum {
    private Momentum() {}

    private static float cx, cz, lastX, lastZ, time, age;
    private static boolean on;

    static void carry(float vx, float vz, float seconds) {
        cx = vx; cz = vz; time = seconds; age = 0f; on = true; lastX = Float.NaN;
    }

    static void stop() { on = false; }
    static boolean active() { return on; }
    static float speed() { return on ? (float) Math.sqrt(cx * cx + cz * cz) : 0f; }

    /** the glider steers the carried velocity directly */
    static void steer(float tx, float tz, float rate, float dt) {
        if (!on) carry(tx, tz, 0.5f);
        float k = Math.min(1f, rate * dt);
        cx += (tx - cx) * k; cz += (tz - cz) * k;
        time = Math.max(time, 0.5f);
    }

    static void frame(net.osaris.alchemist.c.x p, float dt) {
        if (!on) return;
        age += dt;
        if ((p.ap && age > 0.15f) || GameBridge.busy(p) || (time -= dt) <= 0f) { on = false; return; }
        if (!Float.isNaN(lastX)) { cx += (p.al.x - lastX) * 0.5f; cz += (p.al.z - lastZ) * 0.5f; }   // keys steer a bit
        float drag = 1f - Math.min(1f, 0.25f * dt);
        cx *= drag; cz *= drag;
        p.al.x = cx; p.al.z = cz;
        lastX = cx; lastZ = cz;
    }
}
