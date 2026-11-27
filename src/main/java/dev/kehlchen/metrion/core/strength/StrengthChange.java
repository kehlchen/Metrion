package dev.kehlchen.metrion.core.strength;

import java.util.UUID;

public record StrengthChange(UUID player, int oldValue, int newValue, StrengthReason reason) {

    public boolean changed() {
        return oldValue != newValue;
    }
}
