package dev.kehlchen.metrion.core.cooldown;

/**
 * Single place that decides when a cooldown may be reset. Cooldowns are only ever reset by rules listed here.
 *
 * <ul>
 *   <li>Death resets nothing (decision of 2026-11-18).</li>
 *   <li>A weapon switch resets only the cooldowns of the newly selected weapon, never the Mace smash.</li>
 *   <li>Admin actions may reset anything.</li>
 * </ul>
 */
public final class CooldownResetPolicy {

    private CooldownResetPolicy() {}

    /**
     * @param newWeapon weapon key of the newly selected weapon; only used for {@link ResetReason#WEAPON_SWITCH}
     */
    public static boolean mayReset(CooldownId id, ResetReason reason, String newWeapon) {
        return switch (reason) {
            case ADMIN -> true;
            case DEATH -> false;
            case WEAPON_SWITCH -> !id.equals(CooldownId.MACE_SMASH)
                    && newWeapon != null
                    && id.weapon().equals(newWeapon);
        };
    }
}
