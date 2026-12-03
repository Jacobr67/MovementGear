package movementgear;

import com.badlogic.gdx.Gdx;
import edenmod.api.EdenMod;
import edenmod.api.ModApi;

/**
 * Movement Gear: three hand-held gear items crafted at the Assembling Bench (Grappling Hook, Glider, Rangefinder;
 * each works only while it is in your hand) and the Jump Pad build piece.
 * Needs Eden Mod Loader 0.8.0+ (loader API 3: onFrameEnd for the rope and readouts).
 */
public final class MovementMod implements EdenMod {
    public static final String ID = "movement-gear";
    static final String MIN_LOADER = "0.8.0";
    private static long lastFrame;
    private static int errors;

    public MovementMod() { ModApi.log(ID, "Movement Gear loaded (loader " + ModApi.loaderVersion() + ")"); }

    @Override
    public void onDescriptorsLoaded() {
        Config.load();
        Pieces.scan();
        Items.scan();
        if (versionNumber(ModApi.loaderVersion()) < versionNumber(MIN_LOADER))
            ModApi.warn(ID, "needs Eden Mod Loader " + MIN_LOADER + " or newer (this is " + ModApi.loaderVersion() + ")");
    }

    @Override
    public void onBuildMenu(java.util.List<Object> buildMenu) {
        try { Items.addRecipes(); } catch (Throwable t) { ModApi.error(ID, "adding the gear item recipes", t); }
    }

    /** what is in your hand this frame */
    static boolean holdHook, holdGlider, holdRange;
    private static int lastHeld, hints;

    /** Photo Mode (same author) sets this while its free camera is active: the gear then stays out of the way. */
    static boolean photoMode() { return "1".equals(System.getProperty("edenmods.photomode.active")); }

    private static boolean gameHasInput() { return Gdx.input != null && Gdx.input.isCursorCatched() && !GameBridge.typing(); }

    @Override
    public void onFrame() {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        try { frame(dt); }
        catch (Throwable t) { if (errors++ < 10) ModApi.error(ID, "frame", t); reset(); }
    }

    private static void frame(float dt) {
        net.osaris.alchemist.c.x p = GameBridge.player();
        if (!GameBridge.inWorld() || p == null || !ModApi.isOn(ID) || photoMode() || dt <= 0f) { reset(); return; }
        if (GameBridge.busy(p)) { reset(); return; }
        boolean input = gameHasInput();
        int held = Items.held(p);
        holdHook = Config.grapple && held != 0 && held == Items.grapple;
        holdGlider = Config.glider && held != 0 && held == Items.glider;
        holdRange = Config.rangefinder && held != 0 && held == Items.range;
        if (held != lastHeld) { lastHeld = held; if (held != 0) hint(); }
        boolean click = input && Gdx.input.isButtonJustPressed(com.badlogic.gdx.Input$Buttons.LEFT);
        if (!holdHook && Grapple.busy()) Grapple.release(p, false);               // put the hook away: let go
        if (input && holdHook && (click || Gdx.input.isKeyJustPressed(Config.kGrapple))) Grapple.fire(p);
        if (input && Grapple.pulling() && Gdx.input.isKeyJustPressed(Config.jump())) Grapple.release(p, true);
        if (input && holdRange && (click || Gdx.input.isKeyJustPressed(Config.kRange))) Rangefinder.mark(p);
        Grapple.frame(p, dt);
        if (holdGlider) Glider.frame(p, dt, input); else Glider.stop();
        if (Config.pads && Pieces.ready()) Pads.frame(p, dt);
        Momentum.frame(p, dt);
        Rangefinder.frame(p, dt);
    }

    /** a short how-to the first few times you take an item in hand */
    private static void hint() {
        if (hints >= 6) return;
        hints++;
        if (holdHook) Hud.toast("Grappling Hook: click or " + Config.name(Config.kGrapple) + " to fire");
        else if (holdGlider) Hud.toast("Glider: hold " + Config.name(Config.kGlide) + " while falling");
        else if (holdRange) Hud.toast("Rangefinder: click or " + Config.name(Config.kRange) + " to mark");
    }

    private static void reset() {
        holdHook = holdGlider = holdRange = false;
        if (Grapple.busy()) Grapple.cancel();
        Glider.stop();
        Momentum.stop();
        Sounds.stopLoops();
    }

    @Override
    public void onFrameEnd() {
        try {
            net.osaris.alchemist.c.x p = GameBridge.player();
            if (p == null || !GameBridge.inWorld() || !ModApi.isOn(ID) || photoMode()) return;
            Hud.draw(p, Math.min(0.1f, Gdx.graphics.getDeltaTime()));
        } catch (Throwable t) { if (errors++ < 10) ModApi.error(ID, "draw", t); }
    }

    @Override
    public boolean onPieceUse(int behaviourId, Object behaviour, Object part, Object user) {
        if (behaviourId != ModApi.BEHAVIOUR_ELEVATOR || !Pieces.ready()) return false;
        try { return Pads.onUse(part); } catch (Throwable t) { ModApi.error(ID, "use", t); return false; }
    }

    @Override
    public void onPieceUpdate(int behaviourId, Object behaviour, Object part) {
        if (behaviourId != ModApi.BEHAVIOUR_ELEVATOR || !Pieces.ready()) return;
        try { Pads.tick(part); } catch (Throwable t) { if (errors++ < 10) ModApi.error(ID, "update", t); }
    }

    @Override
    public void onPieceMatrix(int behaviourId, Object behaviour, Object part, Object matrix) {
        if (behaviourId != ModApi.BEHAVIOUR_ELEVATOR || !Pieces.ready()) return;
        try { Pads.matrix(part, matrix); } catch (Throwable ignored) {}
    }

    @Override
    public boolean onChatCommand(String cmd) {
        String c = cmd.trim().toLowerCase(java.util.Locale.ROOT);
        if (!c.equals("movement") && !c.startsWith("movement ")) return false;
        String arg = c.length() > 8 ? c.substring(8).trim() : "";
        if (arg.equals("reload")) {
            Config.load();
            GameBridge.say("Movement Gear: settings reloaded from " + Config.file());
        } else {
            GameBridge.say("Movement Gear " + (ModApi.isOn(ID) ? "on" : "off") + ". Craft the gear at the Assembling Bench (Recipes > Tools) and hold it:");
            GameBridge.say(" Grappling Hook: click or " + Config.name(Config.kGrapple) + " to fire (" + Math.round(Config.grappleRange)
                    + " m), click again to let go, " + Config.name(Config.jump()) + " to let go with a hop");
            GameBridge.say(" Glider: hold " + Config.name(Config.kGlide) + " while falling, " + Config.name(Config.kDive) + " to dive");
            GameBridge.say(" Rangefinder: shows distances while held, click or " + Config.name(Config.kRange) + " to mark one");
            GameBridge.say(" Jump pads seen: " + Pads.known() + ". Items found: " + (Items.grapple != 0 && Items.glider != 0 && Items.range != 0 ? "all 3" : "MISSING (see the loader log)")
                    + ". /movement reload re-reads movement.properties");
            if (!ModApi.hookReady("frameEnd")) GameBridge.say("Movement Gear: loader hook frameEnd missing, the rope and readouts are not drawn (needs loader 0.8.0+)");
        }
        return true;
    }

    static int versionNumber(String v) {
        try {
            String[] p = v.split("\\.");
            int n = 0;
            for (int i = 0; i < 3; i++) n = n * 100 + (i < p.length ? Integer.parseInt(p[i].replaceAll("\\D.*", "")) : 0);
            return n;
        } catch (Exception e) { return 0; }
    }
}
