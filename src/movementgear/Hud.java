package movementgear;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector3;

/** The mod's own 2D layer (onFrameEnd): the grapple rope, the crosshair marks, the rangefinder and glide readouts. */
final class Hud {
    private Hud() {}

    private static SpriteBatch batch;
    private static TextureRegion white;
    private static BitmapFont font;
    private static final GlyphLayout layout = new GlyphLayout();
    private static String msg;
    private static float msgTime;
    private static final Vector3 a = new Vector3(), b = new Vector3(), right = new Vector3(), tmp = new Vector3();

    static void toast(String m) { msg = m; msgTime = 2.5f; }

    /** batch + white pixel; the font may be null (then only the rope and marks are drawn, text is skipped) */
    private static void ensure() {
        if (batch != null) return;
        font = ModFont.get(MovementMod.ID);                        // never throws; null = no text (logged once)
        Pixmap p = new Pixmap(1, 1, com.badlogic.gdx.graphics.Pixmap$Format.RGBA8888);
        p.setColor(Color.WHITE); p.fill();
        white = new TextureRegion(new Texture(p)); p.dispose();
        batch = new SpriteBatch(300);
    }

    static void dispose() {
        try { if (batch != null) batch.dispose(); if (white != null) white.getTexture().dispose(); } catch (Throwable ignored) {}
        batch = null; white = null;
    }

    /** the HUD font's scale for a given size factor (the font is drawn at 30 px) */
    private static void size(float k) { font.getData().setScale(k * 0.5f); }

    static void draw(net.osaris.alchemist.c.x p, float dt) {
        boolean rope = Grapple.busy();
        boolean hud = GameBridge.hud();
        boolean marks = hud && (MovementMod.holdRange || MovementMod.holdHook && Rangefinder.inGrapple && !rope && Rangefinder.dist >= 0f);
        if (!rope && !marks && !(hud && Glider.gliding) && msgTime <= 0f) return;
        ensure();
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        if (w <= 0 || h <= 0) return;
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        Gdx.gl.glActiveTexture(GL20.GL_TEXTURE0);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        float s = Math.max(0.8f, h / 1080f);
        boolean text = font != null;
        if (text) size(s * 1.2f);
        batch.begin();
        batch.enableBlending();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        if (rope) rope(p, s);
        float cx = w / 2f, cy = h / 2f;
        if (marks && MovementMod.holdHook && Rangefinder.inGrapple && !rope) {         // small corner brackets: grapple can reach
            batch.setColor(1f, 0.8f, 0.35f, 0.85f);
            float r = 11 * s, l = 5 * s, t = Math.max(1.5f, 1.6f * s);
            for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
                batch.draw(white, cx + sx * r - (sx < 0 ? 0 : l), cy + sy * r - t / 2, l, t);
                batch.draw(white, cx + sx * r - t / 2, cy + sy * r - (sy < 0 ? 0 : l), t, l);
            }
        }
        if (hud && MovementMod.holdRange) {                                   // small cross ticks around the crosshair
            batch.setColor(0.55f, 0.95f, 1f, 0.8f);
            float t = Math.max(1.5f, 1.6f * s), r = 7 * s, l = 6 * s;
            batch.draw(white, cx - r - l, cy - t / 2, l, t); batch.draw(white, cx + r, cy - t / 2, l, t);
            batch.draw(white, cx - t / 2, cy - r - l, t, l); batch.draw(white, cx - t / 2, cy + r, t, l);
        }
        if (text && hud && MovementMod.holdRange) {
            String l1 = Rangefinder.dist < 0f ? "-- m" : fmt(Rangefinder.dist) + " m";
            String l2 = Rangefinder.dist < 0f ? "no target" : (Rangefinder.rise >= 0 ? "\u2191 " : "\u2193 ") + fmt(Math.abs(Rangefinder.rise)) + " m    \u2194 " + fmt(Rangefinder.flat) + " m";
            font.setColor(1f, 0.85f, 0.45f, 0.95f);
            layout.setText(font, l1);
            font.draw(batch, l1, cx + 26 * s, cy + 8 * s + layout.height / 2);
            size(s * 0.95f);
            font.setColor(0.92f, 0.94f, 0.96f, 0.85f);
            font.draw(batch, l2, cx + 26 * s, cy - 10 * s);
            if (Rangefinder.dist >= 0f && Config.grapple && Items.grapple != 0) {
                font.setColor(Rangefinder.inGrapple ? 0.55f : 0.7f, Rangefinder.inGrapple ? 0.95f : 0.7f, Rangefinder.inGrapple ? 0.6f : 0.7f, 0.8f);
                font.draw(batch, Rangefinder.inGrapple ? "grapple in range" : "out of grapple range", cx + 26 * s, cy - 28 * s);
            }
            size(s * 1.2f);
        }
        if (text && hud && Glider.gliding) {
            String g = "GLIDING   " + Math.round(Glider.speed) + " m/s   \u2193 " + fmt(Glider.sink) + " m/s";
            layout.setText(font, g);
            font.setColor(0.85f, 0.95f, 1f, 0.85f);
            font.draw(batch, g, (w - layout.width) / 2f, h * 0.30f);
        }
        if (msgTime > 0f && msg != null) msgTime -= dt;
        if (text && msgTime > 0f && msg != null) {
            layout.setText(font, msg);
            float al = Math.min(1f, msgTime * 2f), x = (w - layout.width) / 2f, y = h * 0.22f;
            batch.setColor(0.05f, 0.06f, 0.08f, 0.55f * al);
            batch.draw(white, x - 12 * s, y - layout.height - 9 * s, layout.width + 24 * s, layout.height + 18 * s);
            font.setColor(1f, 1f, 1f, al);
            font.draw(batch, msg, x, y);
        }
        batch.setColor(Color.WHITE);
        batch.end();
    }

    static String fmt(float v) { return v < 10f ? String.format(java.util.Locale.ROOT, "%.1f", v) : String.valueOf(Math.round(v)); }

    /** rope from the hand to the hook, in perspective (clipped at the camera's near side) */
    private static void rope(net.osaris.alchemist.c.x p, float s) {
        PerspectiveCamera cam = GameBridge.camera();
        Vector3 org = GameBridge.origin();
        right.set(cam.direction).crs(cam.up).nor();
        if (GameBridge.firstPerson()) {                     // from below-right of the view, like a held launcher
            a.set(cam.position).mulAdd(cam.direction, 0.6f).mulAdd(right, 0.32f).mulAdd(cam.up, -0.28f);
        } else {
            a.set(p.ak).add(org).add(0f, 1.15f, 0f).mulAdd(right, 0.3f);
        }
        b.set(Grapple.tip).add(org);
        float da = tmp.set(a).sub(cam.position).dot(cam.direction), db = tmp.set(b).sub(cam.position).dot(cam.direction);
        float near = Math.max(cam.near * 2f, 0.15f);
        if (da < near && db < near) return;
        if (da < near) a.lerp(b, (near - da) / (db - da));
        if (db < near) b.lerp(a, (near - db) / (da - db));
        cam.project(a); cam.project(b);
        float dx = b.x - a.x, dy = b.y - a.y, len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1f) return;
        float ang = (float) Math.toDegrees(Math.atan2(dy, dx));
        float th = Math.max(2f, 3.2f * s);
        batch.setColor(0.10f, 0.10f, 0.11f, 0.95f);
        batch.draw(white, a.x, a.y - th / 2, 0, th / 2, len, th, 1, 1, ang);
        batch.setColor(0.55f, 0.52f, 0.46f, 0.9f);
        batch.draw(white, a.x, a.y - th / 4, 0, th / 4, len, th / 2, 1, 1, ang);
        float k = 6f * s;                                    // the hook head
        batch.setColor(0.85f, 0.65f, 0.25f, 1f);
        batch.draw(white, b.x - k / 2, b.y - k / 2, k / 2, k / 2, k, k, 1, 1, 45f);
    }
}
