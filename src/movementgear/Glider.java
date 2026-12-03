package movementgear;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector3;

/**
 * Glider (only while the Glider item is in your hand). Hold the glide key (default C, not Jump, so the Jet Pack
 * keeps Space) while falling at least a few metres above the ground: you glide forward where you look, sinking
 * slowly. Hold the dive key to dive faster. Let go or touch the ground to stop.
 */
final class Glider {
    private Glider() {}

    static boolean gliding;
    static float speed, sink;
    private static final Vector3 fwd = new Vector3();

    static void frame(net.osaris.alchemist.c.x p, float dt, boolean input) {
        boolean held = input && Gdx.input.isKeyPressed(Config.kGlide);
        if (gliding && (!held || p.ap || Grapple.pulling())) { stop(); return; }
        if (!gliding) {
            if (!held || p.ap || Grapple.pulling() || p.al.y > -1f) return;
            float g = GameBridge.ground(p.ak.x, p.ak.y + 0.2f, p.ak.z);
            if (!Float.isNaN(g) && p.ak.y - g < Config.glideMinHeight) return;
            gliding = true;
            float h = (float) Math.sqrt(p.al.x * p.al.x + p.al.z * p.al.z);
            Momentum.carry(p.al.x, p.al.z, 1f);
            speed = h;
        }
        boolean dive = input && Gdx.input.isKeyPressed(Config.kDive);
        fwd.set(GameBridge.camera().direction);
        fwd.y = 0f;
        if (fwd.len2() < 1e-4f) fwd.set(p.al.x, 0f, p.al.z);
        if (fwd.len2() < 1e-4f) fwd.set(0f, 0f, 1f);
        fwd.nor();
        float target = dive ? Config.diveSpeed : Config.glideSpeed;
        Momentum.steer(fwd.x * target, fwd.z * target, dive ? 1.2f : 1.6f, dt);
        float vy = dive ? -Math.max(Config.glideFall * 3f, Config.diveSpeed * 0.45f) : -Config.glideFall;
        float k = Math.min(1f, (dive ? 3f : 5f) * dt);
        p.al.y = p.al.y + (vy - p.al.y) * k + 35f * dt;          // + gravity of this frame (applied by the game)
        speed = Momentum.speed();
        sink = -vy;
        Sounds.wind(Math.min(0.55f, 0.15f + speed / 50f), 0.8f + speed / 60f);
    }

    static void stop() {
        if (gliding) Sounds.wind(0f, 1f);
        gliding = false;
    }
}
