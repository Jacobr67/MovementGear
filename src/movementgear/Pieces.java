package movementgear;

import edenmod.api.ModApi;

/** Our build pieces. The loader gives descriptor file movement-jump-pad.json a fixed uid (asked, never hard-coded). */
final class Pieces {
    private Pieces() {}
    static final String PAD_FILE = "movement-jump-pad";
    static final int PAD_TOP = partUid("MgJumpPadTop");
    private static volatile int padUid;

    static int partUid(String modelName) { return (modelName.replace('_', '-').replace(' ', '-') + " FBX").hashCode(); }

    static void scan() {
        Integer u = ModApi.descriptorUid(MovementMod.ID, PAD_FILE);
        if (u == null) { ModApi.warn(MovementMod.ID, PAD_FILE + " was not added by the loader: no Jump Pad"); return; }
        padUid = u;
        ModApi.log(MovementMod.ID, "Jump Pad uid " + u);
    }

    static boolean ready() { return padUid != 0; }
    static boolean isPad(int descriptorUid) { return padUid != 0 && descriptorUid == padUid; }
}
