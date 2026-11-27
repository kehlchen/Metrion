package dev.kehlchen.metrion.api;

import java.util.Objects;
import java.util.Optional;

/**
 * Outcome of an Ultimate activation request.
 *
 * @param failure empty on success
 * @param weapon the weapon whose Ultimate was started; only set on success
 * @param remainingMillis remaining cooldown for {@link ActivationFailure#ON_COOLDOWN}, otherwise 0
 * @since 0.4
 */
public record ActivationResult(Optional<ActivationFailure> failure, Optional<Weapon> weapon, long remainingMillis) {

    public ActivationResult {
        Objects.requireNonNull(failure, "failure");
        Objects.requireNonNull(weapon, "weapon");
        if (remainingMillis < 0) {
            throw new IllegalArgumentException("remainingMillis must not be negative");
        }
    }

    public static ActivationResult success(Weapon weapon) {
        return new ActivationResult(Optional.empty(), Optional.of(weapon), 0);
    }

    public static ActivationResult failed(ActivationFailure failure) {
        return new ActivationResult(Optional.of(Objects.requireNonNull(failure)), Optional.empty(), 0);
    }

    public static ActivationResult onCooldown(long remainingMillis) {
        return new ActivationResult(Optional.of(ActivationFailure.ON_COOLDOWN), Optional.empty(), remainingMillis);
    }

    public boolean success() {
        return failure.isEmpty();
    }
}
