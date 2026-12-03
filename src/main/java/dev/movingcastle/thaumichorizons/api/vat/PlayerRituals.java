package dev.movingcastle.thaumichorizons.api.vat;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** The registry of {@link PlayerRitual}s: register from mod construction or setup; the vat reads {@link #all()}. */
public final class PlayerRituals {
    private static final List<PlayerRitual> RITUALS = new CopyOnWriteArrayList<>();

    private PlayerRituals() {
    }

    public static void register(PlayerRitual ritual) {
        if (!RITUALS.contains(ritual)) {
            RITUALS.add(ritual);
        }
    }

    /** The registered rituals, in registration order (an immutable snapshot). */
    public static List<PlayerRitual> all() {
        return List.copyOf(RITUALS);
    }
}
