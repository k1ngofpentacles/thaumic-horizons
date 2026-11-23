package dev.movingcastle.thaumichorizons.lens;

import dev.movingcastle.thaumichorizons.registry.THLens;
import net.minecraft.world.item.Item;
import javax.annotation.Nullable;

/**
 * The five arcane lenses (original {@code lensName()} of the {@code ILens} items): Fire = Illumine, Water = Echo, Earth = Evanescent,
 * Air = Kirlian, Order/Entropy = Scholar's. The id is what is stored on the goggles (component {@code thaumichorizons:lens}) and what
 * the lens wheel sends.
 */
public enum LensType {
    ILLUMINE("illumine"),
    ECHO("echo"),
    EVANESCENT("evanescent"),
    KIRLIAN("kirlian"),
    SCHOLAR("scholar");

    public final String id;

    LensType(String id) {
        this.id = id;
    }

    @Nullable
    public static LensType byId(@Nullable String id) {
        if (id != null) {
            for (LensType type : values()) {
                if (type.id.equals(id)) {
                    return type;
                }
            }
        }
        return null;
    }

    public Item item() {
        return THLens.LENSES.get(this).get();
    }

    public String translationKey() {
        return "item.thaumichorizons.lens_" + this.id;
    }
}
