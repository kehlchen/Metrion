package dev.kehlchen.metrion.core.item;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Pure rules of the Armor passive (decision O-37): which pieces convert, how the durability is carried over and the
 * marker stored on a converted piece. A converted piece is the same item (enchantments, trim, name and all other data
 * stay) with another material; the marker says what it was, so converting back restores the original material.
 */
public final class ArmorConversion {

    private ArmorConversion() {}

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9_.:-]+");
    private static final String VERSION = "a1";

    /** Marker of a converted piece: {@code a1;<effect>;<activation>;<original material>}. */
    public record Marker(String effect, long activationId, String originalMaterial) {
        public Marker {
            Objects.requireNonNull(effect, "effect");
            Objects.requireNonNull(originalMaterial, "originalMaterial");
            if (!TOKEN.matcher(effect).matches() || !originalMaterial.matches("[A-Z0-9_]+")) {
                throw new IllegalArgumentException("invalid armor marker");
            }
        }

        public String encode() {
            return String.join(";", VERSION, effect, Long.toString(activationId), originalMaterial);
        }

        public static Optional<Marker> decode(String stored) {
            if (stored == null) return Optional.empty();
            String[] parts = stored.split(";", -1);
            if (parts.length != 4 || !VERSION.equals(parts[0])) return Optional.empty();
            try {
                return Optional.of(new Marker(parts[1], Long.parseLong(parts[2]), parts[3]));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
    }

    /** DIAMOND_CHESTPLATE becomes NETHERITE_CHESTPLATE; empty for everything that is not a piece of Diamond armor. */
    public static Optional<String> netheriteFor(String materialName) {
        if (materialName == null) return Optional.empty();
        String name = materialName.toUpperCase(Locale.ROOT);
        if (!name.startsWith("DIAMOND_")) return Optional.empty();
        String piece = name.substring("DIAMOND_".length());
        return switch (piece) {
            case "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS" -> Optional.of("NETHERITE_" + piece);
            default -> Optional.empty();
        };
    }

    /**
     * Carries the used durability over proportionally between materials with different maximum durability, so
     * neither conversion nor converting back repairs or breaks a piece. The result stays below the maximum, because
     * a piece that is not broken must not break by being converted.
     *
     * @param damage used durability on the old material (0 = new)
     */
    public static int convertDamage(int damage, int oldMax, int newMax) {
        if (oldMax <= 0 || newMax <= 0) {
            throw new IllegalArgumentException("maximum durability must be positive");
        }
        if (damage <= 0) return 0;
        if (damage >= oldMax) return newMax - 1;
        long scaled = Math.round((double) damage * newMax / oldMax);
        return (int) Math.max(0, Math.min(newMax - 1, scaled));
    }
}
