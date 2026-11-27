package dev.kehlchen.metrion.core.item;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Undo information of one temporary enchantment change on an item (one effect can change several enchantments, for
 * example Power V and Quick Charge V). It is stored on the item itself (persistent data container), so the server
 * saves it together with the player data, also after a crash.
 *
 * <p>Format (one string, stable): {@code v2;<effect>;<activation>;<enchantment>/<previous>/<applied>[,...]}.
 * The previous level is 0 when the item did not have the enchantment.
 *
 * @param effect stable effect id such as {@code mace.wind_burst}
 * @param activationId activation that applied it (informational)
 * @param changes at least one change
 */
public record TempModification(String effect, long activationId, List<Change> changes) {

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9_.:-]+");
    private static final String VERSION = "v2";

    /** One enchantment of the change. */
    public record Change(String enchantment, int previousLevel, int appliedLevel) {
        public Change {
            Objects.requireNonNull(enchantment, "enchantment");
            if (!TOKEN.matcher(enchantment).matches()) {
                throw new IllegalArgumentException("enchantment must be a lower-case key without ';', ',' or '/'");
            }
            if (previousLevel < 0 || appliedLevel < 1) {
                throw new IllegalArgumentException("levels must be previous >= 0 and applied >= 1");
            }
        }

        /**
         * The level after the change is undone. When the current level is not the one this change set, someone else
         * changed it meanwhile and the current level is kept (nothing the player gained is destroyed).
         */
        public int levelAfterRevert(int currentLevel) {
            return currentLevel == appliedLevel ? previousLevel : currentLevel;
        }
    }

    public TempModification {
        Objects.requireNonNull(effect, "effect");
        if (!TOKEN.matcher(effect).matches()) {
            throw new IllegalArgumentException("effect must be a lower-case key without ';', ',' or '/'");
        }
        if (changes == null || changes.isEmpty()) {
            throw new IllegalArgumentException("at least one change is required");
        }
        changes = List.copyOf(changes);
    }

    public String encode() {
        List<String> parts = new ArrayList<>();
        for (Change c : changes) {
            parts.add(c.enchantment() + "/" + c.previousLevel() + "/" + c.appliedLevel());
        }
        return String.join(";", VERSION, effect, Long.toString(activationId), String.join(",", parts));
    }

    /** Parses a stored marker; empty when it is malformed or from an unknown version (the caller must then log it). */
    public static Optional<TempModification> decode(String stored) {
        if (stored == null) {
            return Optional.empty();
        }
        String[] parts = stored.split(";", -1);
        if (parts.length != 4 || !VERSION.equals(parts[0])) {
            return Optional.empty();
        }
        try {
            List<Change> changes = new ArrayList<>();
            for (String item : parts[3].split(",", -1)) {
                String[] f = item.split("/", -1);
                if (f.length != 3) {
                    return Optional.empty();
                }
                changes.add(new Change(f[0], Integer.parseInt(f[1]), Integer.parseInt(f[2])));
            }
            return Optional.of(new TempModification(parts[1], Long.parseLong(parts[2]), changes));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** The level to apply: the wanted level, but never lower than what the item already has. */
    public static int levelToApply(int currentLevel, int wantedLevel) {
        return Math.max(currentLevel, wantedLevel);
    }
}
