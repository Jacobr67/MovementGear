package movementgear;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import edenmod.api.ModApi;

import java.io.File;

/** The mod's own sounds (synthesized by sound/gen_sounds.py), following the game's sound switch and volume. */
final class Sounds {
    private Sounds() {}
    static final String FIRE = "grapple-fire", ATTACH = "grapple-attach", RELEASE = "grapple-release", REEL = "grapple-reel",
            WIND = "glide-wind", PAD = "jump-pad", CLICK = "pad-click", PING = "range-ping";
    private static final java.util.Map<String, Sound> SND = new java.util.HashMap<>();
    private static boolean loaded;
    private static long reelId = -1, windId = -1;

    private static void ensure() {
        if (loaded) return;
        loaded = true;
        File d = ModApi.modFolder(MovementMod.ID);
        for (String n : new String[]{FIRE, ATTACH, RELEASE, REEL, WIND, PAD, CLICK, PING}) {
            try {
                File f = d == null ? null : new File(d, "sounds/" + n + ".ogg");
                if (f != null && f.isFile() && Gdx.audio != null) SND.put(n, Gdx.audio.newSound(Gdx.files.absolute(f.getAbsolutePath())));
            } catch (Throwable t) { ModApi.warn(MovementMod.ID, "sound " + n + ": " + t); }
        }
    }

    private static boolean enabled() { return Config.sounds && GameBridge.soundOn(); }

    static void play(String n, float vol) {
        if (!enabled()) return;
        ensure();
        Sound s = SND.get(n);
        if (s != null) try { s.play(Math.min(1f, vol * GameBridge.soundVolume())); } catch (Throwable ignored) {}
    }

    /** reel loop while the grapple pulls: vol 0 stops it */
    static void reel(float vol) { reelId = loop(REEL, reelId, vol, 1f); }

    /** wind loop while gliding; pitch follows speed */
    static void wind(float vol, float pitch) { windId = loop(WIND, windId, vol, pitch); }

    private static long loop(String n, long id, float vol, float pitch) {
        ensure();
        Sound s = SND.get(n);
        if (s == null) return -1;
        try {
            if (vol <= 0.001f || !enabled()) { if (id != -1) s.stop(id); return -1; }
            float v = Math.min(1f, vol * GameBridge.soundVolume());
            if (id == -1) return s.loop(v, pitch, 0f);
            s.setVolume(id, v); s.setPitch(id, pitch);
            return id;
        } catch (Throwable t) { return -1; }
    }

    static void stopLoops() { reel(0f); wind(0f, 1f); }
}
