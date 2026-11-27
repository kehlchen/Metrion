package dev.kehlchen.metrion.core.unlock;

/** @param retryAtMillis for {@link SelectOutcome#LIMIT_REACHED}: when the next switch is possible; otherwise 0 */
public record SelectResult(SelectOutcome outcome, long retryAtMillis) {

    static SelectResult of(SelectOutcome outcome) {
        return new SelectResult(outcome, 0);
    }

    public boolean success() {
        return outcome == SelectOutcome.SELECTED;
    }
}
