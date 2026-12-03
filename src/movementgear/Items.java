package movementgear;

import edenmod.api.ModApi;

import java.util.ArrayList;
import java.util.List;

/**
 * The three hand-held gear items (Grappling Hook, Glider, Rangefinder). The loader adds their descriptors
 * (data/descriptors/movement-*.json, TypeUid 2 = a tool you hold). Here they get their recipe (cost, unlock,
 * name, inventory preview) and are added to the game's recipe lists right after the Rock Deposit Scanner, in every
 * list the scanner is in (the Assembling Bench "Tools" recipes and the encyclopedia), so they are crafted like it.
 * Each ability only works while its item is the one in your hand (see held()).
 *
 * Game names (build be41d0ea, re-checked by tools/CheckRefs.java):
 *   b.f              a recipe / inventory element: .ep descriptor (.uid, .cost), .ev name, "do" description,
 *                    .ec cost, .dj unlock milestone (b.m) + .di, .eO preview turn, .fd preview zoom, .fe preview height
 *   b.f.c(179)       the Rock Deposit Scanner; b.f.d(uid) any element; b.f.dN "none"
 *   b.f.cJ cL cM cN db dc   recipe lists (cJ = Assembling Bench, cN = cJ + consumables, db/dc = encyclopedia)
 *   b.f.cq cr cs     unlock milestones of the same stage as the scanner's (cs; cq and cr come a little earlier)
 *   b.f.p v ab o n g aa      crafting parts: Iron Beam, Controller, Hydraulic Piston, Rotor, Battery Cell,
 *                    Circuit Board, Antenna
 */
final class Items {
    private Items() {}

    static final String GRAPPLE_FILE = "movement-grappling-hook", GLIDER_FILE = "movement-glider", RANGE_FILE = "movement-rangefinder";
    static volatile int grapple, glider, range;
    private static boolean warnedHeld;

    static void scan() {
        grapple = uid(GRAPPLE_FILE); glider = uid(GLIDER_FILE); range = uid(RANGE_FILE);
        ModApi.log(MovementMod.ID, "gear items: Grappling Hook " + grapple + ", Glider " + glider + ", Rangefinder " + range);
    }

    private static int uid(String file) {
        Integer u = ModApi.descriptorUid(MovementMod.ID, file);
        if (u == null) { ModApi.warn(MovementMod.ID, file + " was not added by the loader: that item is missing"); return 0; }
        return u;
    }

    /** uid of the item in the player's hand (0 = nothing or not one of ours) */
    static int held(net.osaris.alchemist.c.x p) {
        try {
            net.osaris.alchemist.b.f e = p.bz;
            if (e == null || e == net.osaris.alchemist.b.f.dN || e.ep == null) return 0;
            int u = e.ep.uid;
            return u != 0 && (u == grapple || u == glider || u == range) ? u : 0;
        } catch (Throwable t) {
            if (!warnedHeld) { warnedHeld = true; ModApi.warn(MovementMod.ID, "cannot read the item in your hand: " + t); }
            return 0;
        }
    }

    static boolean holding(net.osaris.alchemist.c.x p, int uid) { return uid != 0 && held(p) == uid; }

    /** recipes: called from onBuildMenu, after the game made all its recipe lists. Safe to call again. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void addRecipes() {
        if (grapple == 0 && glider == 0 && range == 0) scan();
        net.osaris.alchemist.b.f none = net.osaris.alchemist.b.f.dN;
        net.osaris.alchemist.b.f scanner = net.osaris.alchemist.b.f.c(179);
        if (scanner == null || scanner == none) { ModApi.warn(MovementMod.ID, "Rock Deposit Scanner recipe not found: gear items not added to the recipes"); return; }
        List<net.osaris.alchemist.b.f> mine = new ArrayList<>();
        net.osaris.alchemist.b.f e;
        net.osaris.alchemist.b.f P = net.osaris.alchemist.b.f.p, V = net.osaris.alchemist.b.f.v, AB = net.osaris.alchemist.b.f.ab,
                O = net.osaris.alchemist.b.f.o, N = net.osaris.alchemist.b.f.n, G = net.osaris.alchemist.b.f.g, AA = net.osaris.alchemist.b.f.aa;
        if ((e = setup(grapple, "Grappling Hook",
                "Hold it and click (or press " + Config.name(Config.kGrapple) + ") to fire a hook at a cliff, rock or anything you built, up to "
                        + Math.round(Config.grappleRange) + " m away, and reel yourself in. Click again to let go, press Jump to let go with a hop.",
                new net.osaris.alchemist.descriptors.Cost(2.0f, AB, 1, P, 2, V, 1), net.osaris.alchemist.b.f.cs)) != null) mine.add(e);
        if ((e = setup(glider, "Glider",
                "Hold it, and hold " + Config.name(Config.kGlide) + " while falling to glide where you look. Hold "
                        + Config.name(Config.kDive) + " to dive. Works together with the Jet Pack.",
                new net.osaris.alchemist.descriptors.Cost(2.0f, P, 3, O, 1, V, 1), net.osaris.alchemist.b.f.cr)) != null) mine.add(e);
        if ((e = setup(range, "Rangefinder",
                "Hold it to see the distance, height and ground distance of what you aim at. Click (or press "
                        + Config.name(Config.kRange) + ") to mark a measurement.",
                new net.osaris.alchemist.descriptors.Cost(2.0f, G, 1, AA, 1, N, 1), net.osaris.alchemist.b.f.cq)) != null) mine.add(e);
        if (mine.isEmpty()) return;
        ArrayList[] lists = {net.osaris.alchemist.b.f.cJ, net.osaris.alchemist.b.f.cL, net.osaris.alchemist.b.f.cM,
                net.osaris.alchemist.b.f.cN, net.osaris.alchemist.b.f.db, net.osaris.alchemist.b.f.dc};
        int added = 0, inLists = 0;
        for (ArrayList l : lists) {
            if (l == null) continue;
            int at = indexOf(l, scanner);
            if (at < 0) continue;
            inLists++;
            for (net.osaris.alchemist.b.f m : mine) {
                if (indexOf(l, m) >= 0) { at = indexOf(l, m); continue; }
                l.add(++at, m);
                added++;
            }
        }
        ModApi.log(MovementMod.ID, "gear items: " + mine.size() + " recipes, " + added + " list entries added (" + inLists + " lists hold the scanner)");
    }

    /** the element's description field is called "do" in the game, a Java keyword, so it is set by reflection */
    private static void setDescription(net.osaris.alchemist.b.f e, String desc) {
        try { net.osaris.alchemist.b.f.class.getField("do").set(e, desc); }
        catch (Throwable t) { ModApi.warn(MovementMod.ID, "could not set the description of " + e.ev + ": " + t); }
    }

    private static int indexOf(List<?> l, Object o) {
        for (int i = 0; i < l.size(); i++) if (l.get(i) == o) return i;
        return -1;
    }

    private static net.osaris.alchemist.b.f setup(int uid, String name, String desc, net.osaris.alchemist.descriptors.Cost cost, net.osaris.alchemist.b.m unlock) {
        if (uid == 0) return null;
        net.osaris.alchemist.b.f e = net.osaris.alchemist.b.f.d(uid);
        if (e == null || e == net.osaris.alchemist.b.f.dN || e.ep == null) { ModApi.warn(MovementMod.ID, name + ": no game element for uid " + uid); return null; }
        e.ev = name;
        setDescription(e, desc);
        e.ec = cost;
        e.ep.cost = cost;
        if (unlock != null) { e.dj = unlock; e.di = true; }
        e.eO = 90f;          // inventory / recipe preview, like the scanner's
        e.fd = 3.2f;
        e.fe = -0.3f;
        return e;
    }
}
