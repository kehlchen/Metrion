package dev.kehlchen.metrion.core.weapon.mace;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SmashCooldownsTest {

    private final UUID player = UUID.randomUUID();
    private final Map<CooldownId, Long> remaining = new HashMap<>();
    private final List<String> starts = new ArrayList<>();

    private SmashCooldowns create() throws ConfigException {
        MaceSettings settings = MaceSettings.from(new HashMap<String, Object>()::get);
        return new SmashCooldowns(
                settings,
                (p, id, duration) -> {
                    starts.add(id + "/" + duration);
                    remaining.put(id, duration);
                },
                (p, id) -> remaining.getOrDefault(id, 0L));
    }

    @Test
    void smashStartsThreeMinutesWithoutPassive() throws ConfigException {
        SmashCooldowns cooldowns = create();
        assertEquals(180_000, cooldowns.startAfterSmash(player, false));
        assertEquals(List.of("mace.smash/180000"), starts);
        assertEquals(180_000, cooldowns.blockedMillis(player));
    }

    @Test
    void passiveShortensItToNinetySecondsAndOnlyThisCooldownIsUsed() throws ConfigException {
        SmashCooldowns cooldowns = create();
        assertEquals(90_000, cooldowns.startAfterSmash(player, true));
        assertEquals(List.of("mace.smash/90000"), starts);
    }

    @Test
    void notBlockedWithoutCooldown() throws ConfigException {
        assertEquals(0, create().blockedMillis(player));
    }

    @Test
    void pauseRestoresTheRemainingTimeAfterwardsExactlyOnce() throws ConfigException {
        SmashCooldowns cooldowns = create();
        remaining.put(CooldownId.MACE_SMASH, 40_000L);
        SmashCooldowns.Pause pause = cooldowns.pause(player);
        assertEquals(40_000, pause.remainingMillis());
        assertEquals(List.of(), starts); // pausing starts and clears nothing
        remaining.put(CooldownId.MACE_SMASH, 0L); // the 30 seconds passed
        pause.resume();
        pause.resume();
        assertEquals(List.of("mace.smash/40000"), starts);
    }

    @Test
    void pauseWithoutRunningCooldownStartsNothing() throws ConfigException {
        SmashCooldowns cooldowns = create();
        SmashCooldowns.Pause pause = cooldowns.pause(player);
        pause.resume();
        assertEquals(0, pause.remainingMillis());
        assertEquals(List.of(), starts);
    }
}
