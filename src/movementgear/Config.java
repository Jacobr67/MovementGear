package movementgear;

import edenmod.api.ModApi;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/** movement.properties in the mod folder. Keys are libGDX key names (G, N, C, SHIFT_LEFT ...). */
final class Config {
    private Config() {}

    static int kGrapple, kRange, kGlide, kDive;
    static boolean grapple, glider, pads, rangefinder, sounds, chatMessages;
    static float grappleRange, grappleSpeed, grappleMaxTime;
    static float glideFall, glideSpeed, diveSpeed, glideMinHeight;
    static float padLow, padMedium, padHigh, padForward;
    static float rangeMax;

    static File file() { File d = ModApi.modFolder(MovementMod.ID); return new File(d == null ? new File(".") : d, "movement.properties"); }

    static void load() {
        Properties p = new Properties();
        File f = file();
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) { p.load(in); }
            catch (Exception e) { ModApi.warn(MovementMod.ID, "could not read " + f + ": " + e); }
        }
        kGrapple = key(p, "keyGrapple", "G");
        kRange = key(p, "keyRangefinder", "N");
        kGlide = key(p, "keyGlide", "C");
        if (kGlide == jump()) ModApi.warn(MovementMod.ID, "keyGlide is the game's Jump key: gliding then fights the Jet Pack (default is C)");
        kDive = key(p, "keyDive", "SHIFT_LEFT");
        grapple = bool(p, "grapple", true);
        glider = bool(p, "glider", true);
        pads = bool(p, "jumpPads", true);
        rangefinder = bool(p, "rangefinder", true);
        sounds = bool(p, "sounds", true);
        chatMessages = bool(p, "chatMessages", false);
        grappleRange = num(p, "grappleRange", 60f, 5f, 200f);
        grappleSpeed = num(p, "grappleSpeed", 24f, 5f, 60f);
        grappleMaxTime = num(p, "grappleMaxTime", 6f, 1f, 30f);
        glideFall = num(p, "glideFallSpeed", 2.5f, 0.5f, 10f);
        glideSpeed = num(p, "glideSpeed", 13f, 3f, 40f);
        diveSpeed = num(p, "diveSpeed", 22f, 5f, 60f);
        glideMinHeight = num(p, "glideMinHeight", 2.5f, 0.5f, 30f);
        padLow = num(p, "padLow", 18f, 5f, 80f);
        padMedium = num(p, "padMedium", 25f, 5f, 80f);
        padHigh = num(p, "padHigh", 32f, 5f, 80f);
        padForward = num(p, "padForward", 6f, 0f, 40f);
        rangeMax = num(p, "rangefinderMax", 1000f, 50f, 3000f);
    }

    /** the game's Jump key (control 40 in its key settings), Space if unknown */
    static int jump() {
        try { int k = net.osaris.alchemist.descriptors.Controls.get(40); return k > 0 && k < 256 ? k : 62; }
        catch (Throwable t) { return 62; }
    }

    static int key(Properties p, String k, String def) {
        String v = p.getProperty(k, def).trim();
        Integer c = code(v);
        if (c == null) { ModApi.warn(MovementMod.ID, k + "=" + v + " is not a key name, using " + def); c = code(def); }
        return c == null ? -1 : c;
    }

    static Integer code(String name) {
        if (name == null || name.isEmpty()) return null;
        try { return com.badlogic.gdx.Input$Keys.class.getField(name.toUpperCase().replace(' ', '_').replace('-', '_')).getInt(null); }
        catch (Exception e) { int c = com.badlogic.gdx.Input$Keys.valueOf(name); return c < 0 ? null : c; }
    }

    static String name(int code) { String s = com.badlogic.gdx.Input$Keys.toString(code); return s == null ? "?" : s; }

    static float num(Properties p, String k, float def, float lo, float hi) {
        try { float v = Float.parseFloat(p.getProperty(k, "" + def).trim()); return Math.max(lo, Math.min(hi, v)); }
        catch (Exception e) { return def; }
    }

    static boolean bool(Properties p, String k, boolean def) {
        String v = p.getProperty(k);
        return v == null ? def : v.trim().equalsIgnoreCase("true") || v.trim().equals("1") || v.trim().equalsIgnoreCase("yes");
    }
}
