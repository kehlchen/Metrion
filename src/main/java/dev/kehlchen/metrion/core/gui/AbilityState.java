package dev.kehlchen.metrion.core.gui;

/**
 * The five states a menu shows for an ability (decision O-46). They are derived from data the plugin already has and
 * add no rule of their own.
 */
public enum AbilityState {
    /** Not unlocked and the unlock materials are not all in the inventory. */
    LOCKED,
    /** Not unlocked, and all unlock materials are in the inventory. */
    UNLOCKABLE,
    /** Unlocked, weapon not selected, Strength is enough. */
    UNLOCKED,
    /** Unlocked, but the Strength requirement is not met (whether or not the weapon is selected). */
    INSUFFICIENT,
    /** Unlocked, weapon selected and Strength is enough: the ability can be used. */
    ACTIVE;

    /**
     * Checked from the top: an unlocked ability is {@link #ACTIVE} when the weapon is selected and Strength is enough,
     * {@link #INSUFFICIENT} when Strength is too low, otherwise {@link #UNLOCKED}; one that is not unlocked is
     * {@link #UNLOCKABLE} when the materials are there, otherwise {@link #LOCKED}.
     *
     * @param hasMaterials only looked at for abilities that are not unlocked yet
     */
    public static AbilityState of(boolean unlocked, boolean weaponSelected, boolean hasMaterials, int strength, int required) {
        if (unlocked) {
            if (strength < required) return INSUFFICIENT;
            return weaponSelected ? ACTIVE : UNLOCKED;
        }
        return hasMaterials ? UNLOCKABLE : LOCKED;
    }

    /** Key part for language files, e.g. {@code insufficient}. */
    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
