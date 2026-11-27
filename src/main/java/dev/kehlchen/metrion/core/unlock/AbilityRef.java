package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.Objects;

/** One ability of one weapon, e.g. the Mace Ultimate. Also the base of its cooldown id ({@code mace.ultimate}). */
public record AbilityRef(Weapon weapon, AbilityKind kind) {

    public AbilityRef {
        Objects.requireNonNull(weapon, "weapon");
        Objects.requireNonNull(kind, "kind");
    }

    public CooldownId cooldownId() {
        return new CooldownId(weapon.key() + "." + kind.key());
    }

    @Override
    public String toString() {
        return weapon.key() + "." + kind.key();
    }
}
