package dev.kehlchen.metrion.core.item;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Marker of a temporary duplicate item (the Sword Ultimate's second sword in the off-hand). The item that stood in
 * that slot before is stored next to the marker (as item bytes, outside this class) and is given back when the
 * duplicate goes away, so a duplicate can never turn into a permanent item and nothing the player owned is lost.
 *
 * <p>Format: {@code d1;<effect>;<activation>}.
 */
public record TempDuplicate(String effect, long activationId) {

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9_.:-]+");
    private static final String VERSION = "d1";

    public TempDuplicate {
        Objects.requireNonNull(effect, "effect");
        if (!TOKEN.matcher(effect).matches()) {
            throw new IllegalArgumentException("effect must be a lower-case key without ';'");
        }
    }

    public String encode() {
        return String.join(";", VERSION, effect, Long.toString(activationId));
    }

    public static Optional<TempDuplicate> decode(String stored) {
        if (stored == null) {
            return Optional.empty();
        }
        String[] parts = stored.split(";", -1);
        if (parts.length != 3 || !VERSION.equals(parts[0])) {
            return Optional.empty();
        }
        try {
            return Optional.of(new TempDuplicate(parts[1], Long.parseLong(parts[2])));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
