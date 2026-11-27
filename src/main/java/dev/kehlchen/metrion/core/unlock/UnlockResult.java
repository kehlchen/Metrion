package dev.kehlchen.metrion.core.unlock;

/** @param recipe the recipe that applies to the ability; null when the request was refused before that */
public record UnlockResult(UnlockOutcome outcome, Recipe recipe) {

    static UnlockResult of(UnlockOutcome outcome) {
        return new UnlockResult(outcome, null);
    }

    public boolean success() {
        return outcome == UnlockOutcome.UNLOCKED;
    }
}
