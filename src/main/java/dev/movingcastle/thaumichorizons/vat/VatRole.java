package dev.movingcastle.thaumichorizons.vat;

import net.minecraft.util.StringRepresentable;

/** What a vat_solid block is (the original's metas 4-7). */
public enum VatRole implements StringRepresentable {
    CONNECTOR("connector"), SHELL("shell"), BASE_CENTRE("base_centre"), CONTROLLER("controller");

    private final String name;

    VatRole(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
