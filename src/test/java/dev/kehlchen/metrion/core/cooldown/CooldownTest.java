package dev.kehlchen.metrion.core.cooldown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CooldownTest {

    private static final CooldownId SWORD_ULT = new CooldownId("sword.ultimate");
    private static final CooldownId MACE_ULT = new CooldownId("mace.ultimate");

    @Test
    void idFormatIsValidated() {
        assertEquals("mace", CooldownId.MACE_SMASH.weapon());
        assertThrows(IllegalArgumentException.class, () -> new CooldownId("Mace.Smash"));
        assertThrows(IllegalArgumentException.class, () -> new CooldownId("smash"));
        assertThrows(IllegalArgumentException.class, () -> new CooldownId("mace."));
    }

    @Test
    void cooldownsUseAbsoluteTimestamps() {
        CooldownBook book = new CooldownBook();
        long end = book.start(SWORD_ULT, 1_000, 180_000);
        assertEquals(181_000, end);
        assertTrue(book.isActive(SWORD_ULT, 100_000));
        assertEquals(81_000, book.remainingMillis(SWORD_ULT, 100_000));
        assertFalse(book.isActive(SWORD_ULT, 181_000));
        assertEquals(0, book.remainingMillis(SWORD_ULT, 200_000));
    }

    @Test
    void differentAbilitiesNeverOverwriteEachOther() {
        CooldownBook book = new CooldownBook();
        book.start(CooldownId.MACE_SMASH, 0, 180_000);
        book.start(MACE_ULT, 0, 120_000);
        assertEquals(180_000, book.remainingMillis(CooldownId.MACE_SMASH, 0));
        assertEquals(120_000, book.remainingMillis(MACE_ULT, 0));
    }

    @Test
    void storedCooldownsKeepRunningAfterReload() {
        CooldownBook first = new CooldownBook();
        first.start(CooldownId.MACE_SMASH, 0, 90_000);
        CooldownBook reloaded = CooldownBook.of(first.snapshot());
        assertTrue(reloaded.isActive(CooldownId.MACE_SMASH, 60_000));
        assertFalse(reloaded.isActive(CooldownId.MACE_SMASH, 90_000));
    }

    @Test
    void purgeRemovesOnlyExpiredEntries() {
        CooldownBook book = CooldownBook.of(Map.of("sword.ultimate", 50L, "mace.ultimate", 500L));
        List<CooldownId> removed = book.purgeExpired(100);
        assertEquals(List.of(SWORD_ULT), removed);
        assertTrue(book.isActive(MACE_ULT, 100));
    }

    @Test
    void nonPositiveDurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CooldownBook().start(SWORD_ULT, 0, 0));
    }

    @Test
    void deathResetsNothing() {
        for (CooldownId id : List.of(CooldownId.MACE_SMASH, MACE_ULT, SWORD_ULT)) {
            assertFalse(CooldownResetPolicy.mayReset(id, ResetReason.DEATH, null));
            assertFalse(CooldownResetPolicy.mayReset(id, ResetReason.DEATH, id.weapon()));
        }
    }

    @Test
    void weaponSwitchNeverResetsMaceSmash() {
        assertFalse(CooldownResetPolicy.mayReset(CooldownId.MACE_SMASH, ResetReason.WEAPON_SWITCH, "mace"));
    }

    @Test
    void weaponSwitchResetsOnlyTheNewWeaponsCooldowns() {
        assertTrue(CooldownResetPolicy.mayReset(MACE_ULT, ResetReason.WEAPON_SWITCH, "mace"));
        assertFalse(CooldownResetPolicy.mayReset(SWORD_ULT, ResetReason.WEAPON_SWITCH, "mace"));
        assertFalse(CooldownResetPolicy.mayReset(SWORD_ULT, ResetReason.WEAPON_SWITCH, null));
    }

    @Test
    void adminMayResetEverything() {
        assertTrue(CooldownResetPolicy.mayReset(CooldownId.MACE_SMASH, ResetReason.ADMIN, null));
    }
}
