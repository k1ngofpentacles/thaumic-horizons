package dev.movingcastle.thaumichorizons.species;

/**
 * Original {@code IEntityInfusedStats}: a species that sets its own attribute values after an infusion has rebuilt it from the
 * old creature's saved data. {@link SpeciesConversion#convert} calls it once the data is in place; it must be idempotent.
 */
public interface InfusedStats {
    void resetStats();
}
