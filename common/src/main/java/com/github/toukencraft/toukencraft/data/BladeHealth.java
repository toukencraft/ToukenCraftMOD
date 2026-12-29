package com.github.toukencraft.toukencraft.data;

/** Durability is integral. Never round HP or clamp it to a whole heart on summon. */
public final class BladeHealth {
    private BladeHealth() {}

    public static float health(int remaining, int maxDamage, float maxHealth) {
        return (float) ((double) maxHealth * remaining / maxDamage);
    }

    public static int remaining(float health, float maxHealth, int maxDamage) {
        if (health <= 0) return 0;
        return Math.clamp(Math.round((double) maxDamage * health / maxHealth), 1, maxDamage);
    }
}
