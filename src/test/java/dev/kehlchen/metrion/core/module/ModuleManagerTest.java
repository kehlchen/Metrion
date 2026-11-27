package dev.kehlchen.metrion.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class ModuleManagerTest {

    private final List<String> events = new ArrayList<>();
    private final List<FakeContext> contexts = new ArrayList<>();
    private final FakeStore store = new FakeStore();

    private static final class FakeStore implements ModuleStateStore {
        final Map<String, Boolean> stored = new HashMap<>();
        final List<String> saves = new ArrayList<>();

        @Override
        public Map<String, Boolean> loadAll() {
            return new HashMap<>(stored);
        }

        @Override
        public void save(String moduleId, boolean enabled) {
            saves.add(moduleId + "=" + enabled);
            stored.put(moduleId, enabled);
        }
    }

    private static final class FakeContext implements ModuleContext {
        final String module;
        final List<Runnable> cleanups = new ArrayList<>();
        int releases;

        FakeContext(String module) {
            this.module = module;
        }

        @Override
        public Logger logger() {
            return Logger.getAnonymousLogger();
        }

        @Override
        public void registerListener(Object listener) {
            addCleanup(() -> {});
        }

        @Override
        public void runRepeating(Runnable task, long periodTicks) {
            addCleanup(() -> {});
        }

        @Override
        public void addCleanup(Runnable cleanup) {
            cleanups.add(cleanup);
        }

        @Override
        public void release() {
            releases++;
            for (int i = cleanups.size() - 1; i >= 0; i--) {
                cleanups.get(i).run();
            }
        }
    }

    private final class TestModule implements Module {
        private final String id;
        private final Set<String> deps;
        private final boolean byDefault;
        private final boolean failOnEnable;

        TestModule(String id, Set<String> deps, boolean byDefault, boolean failOnEnable) {
            this.id = id;
            this.deps = deps;
            this.byDefault = byDefault;
            this.failOnEnable = failOnEnable;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public Set<String> dependencies() {
            return deps;
        }

        @Override
        public boolean enabledByDefault() {
            return byDefault;
        }

        @Override
        public void enable(ModuleContext context) {
            context.registerListener(new Object());
            if (failOnEnable) {
                throw new IllegalStateException("boom");
            }
            events.add("enable:" + id);
        }

        @Override
        public void disable() {
            events.add("disable:" + id);
        }
    }

    private Module module(String id, String... deps) {
        return new TestModule(id, Set.of(deps), true, false);
    }

    private ModuleManager manager() {
        return new ModuleManager(
                m -> {
                    FakeContext c = new FakeContext(m.id());
                    contexts.add(c);
                    return c;
                },
                store,
                Logger.getAnonymousLogger());
    }

    @Test
    void modulesStartDependenciesFirstAndStopInReverse() {
        ModuleManager manager = manager();
        manager.register(module("c", "b"));
        manager.register(module("a"));
        manager.register(module("b", "a"));
        manager.start();
        manager.shutdown();
        assertEquals(
                List.of("enable:a", "enable:b", "enable:c", "disable:c", "disable:b", "disable:a"), events);
    }

    @Test
    void shutdownDoesNotChangeTheStoredAdministratorChoice() {
        ModuleManager manager = manager();
        manager.register(module("a"));
        manager.start();
        manager.shutdown();
        assertTrue(store.saves.isEmpty());
    }

    @Test
    void cannotDisableWhileAnEnabledModuleDependsOnIt() {
        ModuleManager manager = manager();
        manager.register(module("a"));
        manager.register(module("b", "a"));
        manager.start();

        ModuleManager.Result refused = manager.disable("a");
        assertFalse(refused.success());
        assertEquals(ModuleManager.Code.HAS_ACTIVE_DEPENDENTS, refused.code());
        assertEquals(List.of("b"), refused.related());
        assertTrue(manager.isEnabled("a"));

        assertTrue(manager.disable("b").success());
        assertTrue(manager.disable("a").success());
    }

    @Test
    void enablingNeedsEnabledDependencies() {
        store.stored.put("a", false);
        store.stored.put("b", false);
        ModuleManager manager = manager();
        manager.register(module("a"));
        manager.register(module("b", "a"));
        manager.start();

        ModuleManager.Result refused = manager.enable("b");
        assertEquals(ModuleManager.Code.MISSING_DEPENDENCIES, refused.code());
        assertEquals(List.of("a"), refused.related());

        assertTrue(manager.enable("a").success());
        assertTrue(manager.enable("b").success());
    }

    @Test
    void aFailingModuleDoesNotAffectOthersAndIsCleanedUp() {
        ModuleManager manager = manager();
        manager.register(module("good"));
        manager.register(new TestModule("bad", Set.of(), true, true));
        manager.start();

        assertTrue(manager.isEnabled("good"));
        assertFalse(manager.isEnabled("bad"));
        ModuleManager.ModuleInfo info = manager.info("bad").orElseThrow();
        assertEquals(ModuleManager.Status.FAILED, info.status());
        assertTrue(info.failure().contains("boom"));

        FakeContext badContext = contexts.stream().filter(c -> c.module.equals("bad")).findFirst().orElseThrow();
        assertEquals(1, badContext.releases);
    }

    @Test
    void dependentsOfAFailedModuleAreNotStarted() {
        ModuleManager manager = manager();
        manager.register(new TestModule("bad", Set.of(), true, true));
        manager.register(module("child", "bad"));
        manager.start();
        assertFalse(manager.isEnabled("child"));
        assertEquals(ModuleManager.Status.FAILED, manager.info("child").orElseThrow().status());
    }

    @Test
    void disablingReleasesEverythingTheModuleRegistered() {
        ModuleManager manager = manager();
        manager.register(module("a"));
        manager.start();
        manager.disable("a");
        assertEquals(1, contexts.get(0).releases);
        assertEquals(List.of("enable:a", "disable:a"), events);
    }

    @Test
    void stateIsPersistedAndRestoredOnNextStart() {
        ModuleManager first = manager();
        first.register(module("a"));
        first.start();
        first.disable("a");
        assertEquals(List.of("a=false"), store.saves);

        ModuleManager second = manager();
        second.register(module("a"));
        second.start();
        assertFalse(second.isEnabled("a"));
        assertEquals(ModuleManager.Status.DISABLED, second.info("a").orElseThrow().status());
    }

    @Test
    void defaultStateAppliesUntilAnAdministratorDecides() {
        ModuleManager manager = manager();
        manager.register(new TestModule("optional", Set.of(), false, false));
        manager.start();
        assertFalse(manager.isEnabled("optional"));
        assertTrue(manager.enable("optional").success());
        assertEquals(List.of("optional=true"), store.saves);
    }

    @Test
    void refusalCodesAreReported() {
        ModuleManager manager = manager();
        manager.register(module("a"));
        manager.start();
        assertEquals(ModuleManager.Code.UNKNOWN_MODULE, manager.enable("nope").code());
        assertEquals(ModuleManager.Code.ALREADY_IN_STATE, manager.enable("a").code());
    }

    @Test
    void registrationIsValidated() {
        ModuleManager manager = manager();
        manager.register(module("a"));
        assertThrows(IllegalArgumentException.class, () -> manager.register(module("a")));
        assertThrows(IllegalArgumentException.class, () -> manager.register(module("Bad_Id")));
        manager.start();
        assertThrows(IllegalStateException.class, () -> manager.register(module("late")));
    }

    @Test
    void invalidDependencyGraphFailsAtStart() {
        ModuleManager manager = manager();
        manager.register(module("a", "b"));
        manager.register(module("b", "a"));
        assertThrows(IllegalArgumentException.class, manager::start);
    }
}
