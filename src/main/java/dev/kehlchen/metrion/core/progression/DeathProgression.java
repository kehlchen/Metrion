package dev.kehlchen.metrion.core.progression;

import dev.kehlchen.metrion.core.strength.StrengthRules;
import java.util.OptionalInt;

/**
 * Pure Strength outcome of one player death: the victim always loses one level, a killer other than the victim gets
 * one level or, at the maximum, a Strength Bottle drops instead. A victim who had no Strength left has nothing to
 * give: the killer then gets neither a level nor a bottle (setting {@code kill-needs-victim-strength}).
 */
public final class DeathProgression {

    /**
     * @param killerNew new value of the killer; empty when there is no killer or the killer gets nothing
     * @param victimHadNothing the victim had no Strength to give and the setting made the killer go away empty-handed
     */
    public record Resolution(int victimNew, OptionalInt killerNew, boolean dropBottle, boolean victimHadNothing) {}

    private final StrengthRules rules;
    private final boolean killNeedsVictimStrength;

    public DeathProgression(StrengthRules rules, boolean killNeedsVictimStrength) {
        this.rules = rules;
        this.killNeedsVictimStrength = killNeedsVictimStrength;
    }

    public Resolution resolve(int victimStrength, OptionalInt killerStrength) {
        int victimNew = rules.afterDeath(victimStrength);
        if (killerStrength.isEmpty()) {
            return new Resolution(victimNew, OptionalInt.empty(), false, false);
        }
        if (killNeedsVictimStrength && rules.clamp(victimStrength) <= rules.min()) {
            return new Resolution(victimNew, OptionalInt.empty(), false, true);
        }
        StrengthRules.KillOutcome kill = rules.onKill(killerStrength.getAsInt());
        return new Resolution(victimNew, OptionalInt.of(kill.newStrength()), kill.dropBottle(), false);
    }
}
