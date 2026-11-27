package dev.kehlchen.metrion.core.weapon.bow;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * {@code modules.weapon-bow.*}. Decisions O-20 and O-34: each successful arrow hit applies exactly one random debuff
 * from the pool (default: Slowness I 2 s, Weakness I 3 s, Mining Fatigue I 2 s, Hunger I 3 s), arrows pierce shields;
 * the Ultimate gives 3 shot attempts, swaps positions with the first valid player hit and ends after the last
 * attempt; the cooldown always starts.
 */
public record BowSettings(
        List<Debuff> debuffs,
        int attempts,
        long ultimateCooldownMillis,
        boolean blockOtherWorld,
        boolean blockSpectator,
        boolean blockVehicleOrPassengers) {

    private static final Pattern EFFECT_KEY = Pattern.compile("[a-z0-9_.:-]{1,64}");

    /** One entry of the debuff pool. {@code effect} is the vanilla potion effect key, for example {@code slowness}. */
    public record Debuff(String effect, int level, long durationMillis, boolean enabled) {
        public Debuff {
            if (!EFFECT_KEY.matcher(effect).matches() || level < 1 || level > 255 || durationMillis <= 0) {
                throw new IllegalArgumentException("invalid debuff entry");
            }
        }
    }

    public BowSettings {
        debuffs = List.copyOf(debuffs);
        if (attempts < 1 || ultimateCooldownMillis <= 0) {
            throw new IllegalArgumentException("invalid bow settings");
        }
    }

    public static List<Debuff> defaultDebuffs() {
        return List.of(
                new Debuff("slowness", 1, 2000, true),
                new Debuff("weakness", 1, 3000, true),
                new Debuff("mining_fatigue", 1, 2000, true),
                new Debuff("hunger", 1, 3000, true));
    }

    public static BowSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-bow");
        int attempts = r.integer("ultimate.attempts", 3, 1, 100);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 300);
        boolean world = r.bool("ultimate.block-other-world", true);
        boolean spectator = r.bool("ultimate.block-spectator", true);
        boolean vehicle = r.bool("ultimate.block-vehicle-or-passengers", true);
        List<Debuff> debuffs = new ArrayList<>();
        Object raw = r.raw("passive.debuffs");
        if (raw == null) {
            debuffs.addAll(defaultDebuffs());
        } else if (raw instanceof List<?> list) {
            int index = 0;
            for (Object item : list) {
                index++;
                parseEntry(r, index, item, debuffs);
            }
        } else {
            r.error("modules.weapon-bow.passive.debuffs must be a list");
        }
        r.finish();
        return new BowSettings(debuffs, attempts, cooldown, world, spectator, vehicle);
    }

    private static void parseEntry(SettingsReader r, int index, Object item, List<Debuff> out) {
        String where = "modules.weapon-bow.passive.debuffs[" + index + "]";
        if (!(item instanceof Map<?, ?> map)) {
            r.error(where + " must be a section with effect, level, duration-seconds and enabled");
            return;
        }
        Object effect = map.get("effect");
        Object level = map.get("level");
        Object seconds = map.get("duration-seconds");
        Object enabled = map.get("enabled");
        if (!(effect instanceof String name) || !EFFECT_KEY.matcher(name).matches()) {
            r.error(where + ".effect must be a vanilla potion effect key such as slowness");
            return;
        }
        if (!(level instanceof Integer lvl) || lvl < 1 || lvl > 255) {
            r.error(where + ".level must be a whole number from 1 to 255");
            return;
        }
        if (!(seconds instanceof Number sec) || !Double.isFinite(sec.doubleValue()) || sec.doubleValue() <= 0 || sec.doubleValue() > 3600) {
            r.error(where + ".duration-seconds must be a number greater than zero");
            return;
        }
        if (enabled != null && !(enabled instanceof Boolean)) {
            r.error(where + ".enabled must be true or false");
            return;
        }
        out.add(new Debuff(name, lvl, Math.round(sec.doubleValue() * 1000), enabled == null || (Boolean) enabled));
    }

    /** The enabled entries; one of them is chosen at random for each hit. */
    public List<Debuff> activeDebuffs() {
        return debuffs.stream().filter(Debuff::enabled).toList();
    }
}
