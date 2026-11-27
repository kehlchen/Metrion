package dev.kehlchen.metrion.core.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class AbilityServiceTest {

    private static final Logger LOG = Logger.getLogger("ability-test");

    static {
        LOG.setLevel(Level.OFF);
    }

    private final UUID player = UUID.randomUUID();
    private final AtomicLong now = new AtomicLong(1_000);
    private final List<String> cooldownStarts = new ArrayList<>();
    private final List<String> ended = new ArrayList<>();
    private final List<String> log = new ArrayList<>();

    private final AbilityEvents events = new AbilityEvents() {
        @Override
        public boolean beforeActivate(UUID p, Weapon weapon, ActivationSource source) {
            return true;
        }

        @Override
        public void afterEnd(UUID p, Weapon weapon, AbilityEndReason reason) {
            ended.add(weapon.key() + ":" + reason);
        }
    };

    private AbilityService service(Map<String, Object> config) throws ConfigException {
        AbilityService service = new AbilityService(
                (uuid, id, duration) -> cooldownStarts.add(id + "/" + duration), now::get, events, LOG);
        service.enable(AbilitySettings.from(config::get));
        return service;
    }

    /** Test Ultimate with a fixed duration and two effects that are undone in reverse order. */
    private final class TestUltimate implements Ultimate {
        final long duration;
        AbilityContext context;
        boolean failAfterFirstEffect;
        boolean failingUndo;

        TestUltimate(long duration) {
            this.duration = duration;
        }

        @Override
        public Weapon weapon() {
            return Weapon.SWORD;
        }

        @Override
        public long cooldownMillis() {
            return 180_000;
        }

        @Override
        public long durationMillis() {
            return duration;
        }

        @Override
        public void start(AbilityContext ctx) {
            context = ctx;
            log.add("effect1");
            ctx.addUndo(() -> log.add("undo1"));
            if (failAfterFirstEffect) throw new IllegalStateException("start failed");
            log.add("effect2");
            ctx.addUndo(() -> {
                log.add("undo2");
                if (failingUndo) throw new IllegalStateException("undo failed");
            });
        }
    }

    @Test
    void cooldownStartsAfterTheEndNotAtActivation() throws Exception {
        AbilityService service = service(Map.of());
        assertTrue(service.start(player, new TestUltimate(15_000)));
        assertTrue(service.isActive(player));
        assertTrue(cooldownStarts.isEmpty(), "no cooldown while the ability is running");
        now.addAndGet(15_000);
        service.tick();
        assertFalse(service.isActive(player));
        assertEquals(List.of("sword.ultimate/180000"), cooldownStarts);
        assertEquals(List.of("sword:EXPIRED"), ended);
    }

    @Test
    void tickDoesNotEndAnAbilityEarly() throws Exception {
        AbilityService service = service(Map.of());
        service.start(player, new TestUltimate(15_000));
        now.addAndGet(14_999);
        service.tick();
        assertTrue(service.isActive(player));
    }

    @Test
    void effectsAreUndoneNewestFirstBeforeTheCooldownStarts() throws Exception {
        AbilityService service = service(Map.of());
        service.start(player, new TestUltimate(15_000));
        service.end(player, AbilityEndReason.COMPLETED);
        assertEquals(List.of("effect1", "effect2", "undo2", "undo1"), log);
        assertEquals(1, cooldownStarts.size());
    }

    @Test
    void aFailingUndoDoesNotBlockTheOthers() throws Exception {
        AbilityService service = service(Map.of());
        TestUltimate ultimate = new TestUltimate(15_000);
        ultimate.failingUndo = true;
        service.start(player, ultimate);
        service.end(player, AbilityEndReason.COMPLETED);
        assertTrue(log.contains("undo1"));
        assertFalse(service.isActive(player));
        assertEquals(1, cooldownStarts.size());
    }

    @Test
    void aFailingStartUndoesWhatWasAppliedAndStartsNoCooldown() throws Exception {
        AbilityService service = service(Map.of());
        TestUltimate ultimate = new TestUltimate(15_000);
        ultimate.failAfterFirstEffect = true;
        assertFalse(service.start(player, ultimate));
        assertEquals(List.of("effect1", "undo1"), log);
        assertFalse(service.isActive(player));
        assertTrue(cooldownStarts.isEmpty());
    }

    @Test
    void endingTwiceIsHarmless() throws Exception {
        AbilityService service = service(Map.of());
        service.start(player, new TestUltimate(15_000));
        service.end(player, AbilityEndReason.DEATH);
        service.end(player, AbilityEndReason.QUIT);
        assertEquals(1, cooldownStarts.size());
        assertEquals(1, ended.size());
    }

    @Test
    void onlyOneUltimatePerPlayer() throws Exception {
        AbilityService service = service(Map.of());
        assertTrue(service.start(player, new TestUltimate(15_000)));
        assertFalse(service.start(player, new TestUltimate(15_000)));
    }

    @Test
    void anAbilityCanFinishItselfWithOrWithoutCooldown() throws Exception {
        AbilityService service = service(Map.of());
        TestUltimate first = new TestUltimate(0);
        service.start(player, first);
        now.addAndGet(10_000_000);
        service.tick();
        assertTrue(service.isActive(player), "no fixed duration: only the ability itself ends it");
        first.context.finish(true);
        assertEquals(1, cooldownStarts.size());
        assertFalse(first.context.isActive());

        TestUltimate second = new TestUltimate(0);
        service.start(player, second);
        second.context.finish(false);
        assertEquals(1, cooldownStarts.size(), "finish(false) starts no cooldown");
        second.context.finish(true); // already ended: ignored
        assertEquals(1, cooldownStarts.size());
        assertEquals(List.of("sword:COMPLETED", "sword:COMPLETED_WITHOUT_COOLDOWN"), ended);
    }

    @Test
    void interruptionCooldownsFollowTheSettings() throws Exception {
        // defaults decided in O-13: everything but module-disabled starts the cooldown
        for (AbilityEndReason reason : List.of(
                AbilityEndReason.DEATH, AbilityEndReason.QUIT, AbilityEndReason.SHUTDOWN,
                AbilityEndReason.WEAPON_SWITCH, AbilityEndReason.STRENGTH_LOSS)) {
            cooldownStarts.clear();
            AbilityService service = service(Map.of());
            service.start(player, new TestUltimate(15_000));
            service.end(player, reason);
            assertEquals(1, cooldownStarts.size(), reason.name());
        }
        cooldownStarts.clear();
        AbilityService service = service(Map.of());
        service.start(player, new TestUltimate(15_000));
        service.disable();
        assertTrue(cooldownStarts.isEmpty(), "switching the module off starts no cooldown");
        assertEquals("sword:MODULE_DISABLED", ended.get(ended.size() - 1));
        assertFalse(service.isEnabled());
    }

    @Test
    void settingsCanTurnInterruptionCooldownsOff() throws Exception {
        AbilityService service = service(Map.of("modules.ability.cooldown-on-interrupt.death", false));
        service.start(player, new TestUltimate(15_000));
        service.end(player, AbilityEndReason.DEATH);
        assertTrue(cooldownStarts.isEmpty());
    }

    @Test
    void errorEndStartsNoCooldownAndCannotBeConfigured() throws Exception {
        AbilitySettings settings = AbilitySettings.from(Map.<String, Object>of()::get);
        assertFalse(settings.startsCooldown(AbilityEndReason.ERROR));
        assertTrue(settings.startsCooldown(AbilityEndReason.COMPLETED));
        assertTrue(settings.startsCooldown(AbilityEndReason.EXPIRED));
        assertFalse(settings.startsCooldown(AbilityEndReason.COMPLETED_WITHOUT_COOLDOWN));
    }

    @Test
    void invalidSettingsAreRejected() {
        Map<String, Object> bad = new HashMap<>();
        bad.put("modules.ability.cooldown-on-interrupt.death", "no");
        assertThrows(ConfigException.class, () -> AbilitySettings.from(bad::get));
    }

    @Test
    void cooldownFailureDoesNotLeaveTheAbilityActive() throws Exception {
        AbilityService service = new AbilityService(
                (uuid, id, duration) -> {
                    throw new IllegalStateException("not loaded");
                },
                now::get,
                events,
                LOG);
        service.enable(AbilitySettings.from(Map.<String, Object>of()::get));
        service.start(player, new TestUltimate(15_000));
        service.end(player, AbilityEndReason.QUIT);
        assertFalse(service.isActive(player));
        assertEquals(1, ended.size());
    }

    @Test
    void endAllEndsEveryone() throws Exception {
        AbilityService service = service(Map.of());
        UUID other = UUID.randomUUID();
        service.start(player, new TestUltimate(15_000));
        service.start(other, new TestUltimate(15_000));
        service.endAll(AbilityEndReason.SHUTDOWN);
        assertTrue(service.activePlayers().isEmpty());
        assertEquals(2, cooldownStarts.size());
    }

    @Test
    void doesNotStartWhileModuleIsOff() throws Exception {
        AbilityService service = service(Map.of());
        service.disable();
        assertFalse(service.start(player, new TestUltimate(15_000)));
    }

    @Test
    void cooldownIdOfAnUltimateHasTheWeaponPrefix() {
        assertEquals("sword", new CooldownId("sword.ultimate").weapon());
    }

    @Test
    void endWeaponOnlyEndsThatWeaponsUltimates() throws Exception {
        AbilityService service = service(Map.of());
        UUID other = UUID.randomUUID();
        service.start(player, new TestUltimate(15_000)); // SWORD
        service.start(other, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.MACE;
            }

            @Override
            public long cooldownMillis() {
                return 1_000;
            }

            @Override
            public long durationMillis() {
                return 15_000;
            }

            @Override
            public void start(AbilityContext context) {}
        });
        service.endWeapon(Weapon.MACE, AbilityEndReason.MODULE_DISABLED);
        assertTrue(service.isActive(player));
        assertFalse(service.isActive(other));
    }
}
