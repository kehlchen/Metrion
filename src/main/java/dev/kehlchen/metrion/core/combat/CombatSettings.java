package dev.kehlchen.metrion.core.combat;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * {@code modules.combat.*}. Documentation (combat.md): the tag duration is configurable, teleports are blocked while
 * tagged, messages are configurable. The duration default is 30 seconds (decision O-01); which teleport causes are
 * blocked is the recommendation of O-05. The remaining switches are listed in open-items.md (O-52 and O-53).
 *
 * @param blockedCauses names of {@code PlayerTeleportEvent.TeleportCause} values, upper case; the Paper side checks
 *     that every name exists
 */
public record CombatSettings(
        long tagMillis,
        boolean tagBlockedHits,
        boolean endOnDeath,
        boolean notifyEnter,
        boolean notifyLeave,
        boolean blockTeleports,
        Set<String> blockedCauses) {

    public CombatSettings {
        if (tagMillis <= 0) {
            throw new IllegalArgumentException("tagMillis must be greater than zero");
        }
        blockedCauses = Set.copyOf(blockedCauses);
    }

    public static final List<String> DEFAULT_BLOCKED_CAUSES = List.of("COMMAND", "PLUGIN", "UNKNOWN");

    public static CombatSettings from(ValueSource source) throws ConfigException {
        SettingsReader r = new SettingsReader(source, "modules.combat");
        long tag = r.seconds("tag-seconds", 30);
        boolean blockedHits = r.bool("tag-blocked-hits", true);
        boolean endOnDeath = r.bool("end-on-death", true);
        boolean notifyEnter = r.bool("notify.enter", true);
        boolean notifyLeave = r.bool("notify.leave", true);
        boolean block = r.bool("teleport.block", true);

        Set<String> causes = new LinkedHashSet<>();
        Object raw = r.raw("teleport.blocked-causes");
        if (raw == null) {
            causes.addAll(DEFAULT_BLOCKED_CAUSES);
        } else if (raw instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof String name && !name.isBlank()) {
                    causes.add(name.trim().toUpperCase(Locale.ROOT));
                } else {
                    r.error("modules.combat.teleport.blocked-causes must be a list of teleport cause names (found '" + item + "')");
                }
            }
        } else {
            r.error("modules.combat.teleport.blocked-causes must be a list of teleport cause names");
        }
        r.finish();
        return new CombatSettings(tag, blockedHits, endOnDeath, notifyEnter, notifyLeave, block, causes);
    }

    /** Names that are not in {@code known}; the Paper side passes the names of the real enum. */
    public List<String> unknownCauses(Set<String> known) {
        List<String> unknown = new ArrayList<>();
        for (String name : blockedCauses) {
            if (!known.contains(name)) unknown.add(name);
        }
        unknown.sort(String::compareTo);
        return unknown;
    }
}
