package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ActionTableTest {

    @Test
    void runsTheActionOfAnAcceptedClick() {
        ActionTable<List<String>> table = new ActionTable<>();
        table.put(10, ClickKind.LEFT_ONLY, log -> log.add("ran"));
        List<String> log = new ArrayList<>();
        assertEquals(ActionTable.Result.RAN, table.dispatch(10, ClickKind.LEFT, log));
        assertEquals(List.of("ran"), log);
    }

    @Test
    void otherClickKindsDoNotRunTheAction() {
        ActionTable<List<String>> table = new ActionTable<>();
        table.put(10, ClickKind.LEFT_ONLY, log -> log.add("ran"));
        List<String> log = new ArrayList<>();
        assertEquals(ActionTable.Result.WRONG_CLICK, table.dispatch(10, ClickKind.RIGHT, log));
        assertEquals(ActionTable.Result.WRONG_CLICK, table.dispatch(10, ClickKind.SHIFT_LEFT, log));
        assertEquals(ActionTable.Result.WRONG_CLICK, table.dispatch(10, ClickKind.OTHER, log));
        assertTrue(log.isEmpty());
    }

    @Test
    void anActionCanAcceptSeveralKinds() {
        ActionTable<List<String>> table = new ActionTable<>();
        table.put(3, ClickKind.PRIMARY, log -> log.add("ran"));
        List<String> log = new ArrayList<>();
        for (ClickKind kind : List.of(ClickKind.LEFT, ClickKind.RIGHT, ClickKind.SHIFT_LEFT, ClickKind.SHIFT_RIGHT)) {
            assertEquals(ActionTable.Result.RAN, table.dispatch(3, kind, log));
        }
        assertEquals(4, log.size());
        assertEquals(ActionTable.Result.WRONG_CLICK, table.dispatch(3, ClickKind.OTHER, log));
    }

    @Test
    void emptySlotsHaveNoAction() {
        ActionTable<List<String>> table = new ActionTable<>();
        assertEquals(ActionTable.Result.NO_ACTION, table.dispatch(0, ClickKind.LEFT, new ArrayList<>()));
        assertFalse(table.has(0));
    }

    @Test
    void aSecondActionOnTheSameSlotIsALayoutBug() {
        ActionTable<List<String>> table = new ActionTable<>();
        table.put(5, ClickKind.LEFT_ONLY, log -> {});
        assertThrows(IllegalStateException.class, () -> table.put(5, ClickKind.LEFT_ONLY, log -> {}));
        assertEquals(1, table.size());
    }

    @Test
    void invalidRegistrationsAreRefused() {
        ActionTable<List<String>> table = new ActionTable<>();
        assertThrows(IllegalArgumentException.class, () -> table.put(54, ClickKind.LEFT_ONLY, log -> {}));
        assertThrows(IllegalArgumentException.class, () -> table.put(-1, ClickKind.LEFT_ONLY, log -> {}));
        assertThrows(IllegalArgumentException.class, () -> table.put(1, Set.of(), log -> {}));
        assertThrows(IllegalArgumentException.class, () -> table.put(1, Set.of(ClickKind.OTHER), log -> {}));
        assertEquals(0, table.size());
    }

    @Test
    void exceptionsOfActionsPropagateToTheCaller() {
        ActionTable<List<String>> table = new ActionTable<>();
        table.put(2, ClickKind.LEFT_ONLY, log -> {
            throw new IllegalStateException("boom");
        });
        assertThrows(IllegalStateException.class, () -> table.dispatch(2, ClickKind.LEFT, new ArrayList<>()));
    }
}
