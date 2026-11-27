package dev.kehlchen.metrion.core.weapon.sword;

/**
 * Combo state of one player (decision O-30). Hits count against any player; there is no time limit between hits for
 * the passive. Ultimate combo: the time limit runs from the first hit of the combo. A miss resets both combos. The
 * "Ultimate ready" flag is not part of this class, it is stored by the progress service.
 */
public final class SwordCombo {

    private final int passiveHitsNeeded;
    private final int ultimateHitsNeeded;
    private final long ultimateWindowMillis;

    private int passiveHits;
    private int ultimateHits;
    private long ultimateStart;

    public SwordCombo(int passiveHitsNeeded, int ultimateHitsNeeded, long ultimateWindowMillis) {
        if (passiveHitsNeeded < 1 || ultimateHitsNeeded < 1 || ultimateWindowMillis <= 0) {
            throw new IllegalArgumentException("combo sizes and window must be positive");
        }
        this.passiveHitsNeeded = passiveHitsNeeded;
        this.ultimateHitsNeeded = ultimateHitsNeeded;
        this.ultimateWindowMillis = ultimateWindowMillis;
    }

    /** Attacks are critical hits now: the passive combo is complete and no miss has happened since. */
    public boolean critActive() {
        return passiveHits >= passiveHitsNeeded;
    }

    public int passiveHits() {
        return passiveHits;
    }

    public int ultimateHits() {
        return ultimateHits;
    }

    /**
     * A valid hit against a player.
     *
     * @param passiveEnabled the passive can be used right now (selected, unlocked, Strength)
     * @param ultimateEnabled the Ultimate can be used right now
     * @return true when this hit completed the Ultimate combo (the caller marks the Ultimate ready)
     */
    public boolean hit(long now, boolean passiveEnabled, boolean ultimateEnabled) {
        if (passiveEnabled) {
            passiveHits = Math.min(passiveHitsNeeded, passiveHits + 1);
        } else {
            passiveHits = 0;
        }
        if (!ultimateEnabled) {
            ultimateHits = 0;
            return false;
        }
        int before = ultimateHits;
        if (before == 0 || now - ultimateStart > ultimateWindowMillis) {
            ultimateHits = 1; // a new combo starts with this hit
            ultimateStart = now;
            before = 0;
        } else if (before < ultimateHitsNeeded) {
            ultimateHits = before + 1;
        }
        return before < ultimateHitsNeeded && ultimateHits == ultimateHitsNeeded;
    }

    /** An attack that did not hit a player. */
    public void miss() {
        reset();
    }

    /** Death, logout, weapon switch, lost Strength requirement. */
    public void reset() {
        passiveHits = 0;
        ultimateHits = 0;
        ultimateStart = 0;
    }

    public boolean isIdle() {
        return passiveHits == 0 && ultimateHits == 0;
    }
}
