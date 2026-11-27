package dev.kehlchen.metrion.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.StrengthChangeReason;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ApiParityTest {

    @Test
    void everyInternalStrengthReasonHasAPublicCounterpart() {
        // Metrion.java converts with valueOf(name): a missing name would throw inside the listener.
        Set<String> publicNames = Arrays.stream(StrengthChangeReason.values()).map(Enum::name).collect(Collectors.toSet());
        for (StrengthReason reason : StrengthReason.values()) {
            assertTrue(publicNames.contains(reason.name()), "missing public reason for " + reason);
        }
    }

    @Test
    void weaponKeysAreStableAndRoundTrip() {
        assertEquals(9, Weapon.values().length);
        for (Weapon weapon : Weapon.values()) {
            assertEquals(Optional.of(weapon), Weapon.fromKey(weapon.key()));
            assertEquals(Optional.of(weapon), Weapon.fromKey(weapon.key().toUpperCase()));
        }
        assertEquals("mace", Weapon.MACE.key());
        assertEquals(Optional.empty(), Weapon.fromKey("amour"));
        assertEquals(Optional.empty(), Weapon.fromKey(null));
    }

    @Test
    void abilityKindKeysRoundTrip() {
        assertEquals(Optional.of(AbilityKind.ULTIMATE), AbilityKind.fromKey("ultimate"));
        assertEquals(Optional.of(AbilityKind.PASSIVE), AbilityKind.fromKey("PASSIVE"));
        assertEquals(Optional.empty(), AbilityKind.fromKey("both"));
    }
}
