package dev.movingcastle.thaumichorizons.soul;

/**
 * A block entity that takes the soul fragments a {@link SoulSieveBlockEntity} frees (original {@code ISoulReceiver}). Sits directly
 * above the sieve; Thaumaturge's jar brain is also a receiver, handled by the sieve itself.
 */
public interface ISoulReceiver {
    /** Whether the next soul bits would be used (the sieve stops while this is false). */
    boolean canAcceptSouls();

    /** Soul bits from one sieve tick: {@code 1 + the Aer boost}. */
    void addSoulBits(int bits);
}
