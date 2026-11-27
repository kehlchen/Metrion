package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NavigationTest {

    @Test
    void startsEmpty() {
        Navigation<String> nav = new Navigation<>(8);
        assertNull(nav.current());
        assertFalse(nav.canGoBack());
        assertTrue(nav.back().isEmpty());
    }

    @Test
    void openingRemembersWhereTheViewerCameFrom() {
        Navigation<String> nav = new Navigation<>(8);
        nav.open("select");
        nav.open("detail");
        nav.open("unlock");
        assertEquals("unlock", nav.current());
        assertEquals("detail", nav.back().orElseThrow());
        assertEquals("select", nav.back().orElseThrow());
        assertTrue(nav.back().isEmpty());
        assertEquals("select", nav.current()); // unchanged when there is nothing to go back to
    }

    @Test
    void openingTheCurrentMenuAgainChangesNothing() {
        Navigation<String> nav = new Navigation<>(8);
        nav.open("select");
        nav.open("select");
        assertEquals(0, nav.historySize());
    }

    @Test
    void openingAnEarlierMenuReturnsToItInsteadOfGrowing() {
        Navigation<String> nav = new Navigation<>(8);
        nav.open("select");
        nav.open("detail");
        nav.open("limits");
        nav.open("select"); // e.g. a menu that links "to the main menu"
        assertEquals("select", nav.current());
        assertEquals(0, nav.historySize());
        nav.open("detail");
        assertEquals(1, nav.historySize());
    }

    @Test
    void twoMenusLinkingToEachOtherDoNotBuildAChain() {
        Navigation<String> nav = new Navigation<>(8);
        nav.open("a");
        for (int i = 0; i < 50; i++) {
            nav.open("b");
            nav.open("a");
        }
        assertEquals("a", nav.current());
        assertEquals(0, nav.historySize());
    }

    @Test
    void historyIsCappedAndForgetsTheOldestFirst() {
        Navigation<Integer> nav = new Navigation<>(3);
        for (int i = 1; i <= 10; i++) {
            nav.open(i);
        }
        assertEquals(3, nav.historySize());
        assertEquals(9, nav.back().orElseThrow());
        assertEquals(8, nav.back().orElseThrow());
        assertEquals(7, nav.back().orElseThrow());
        assertTrue(nav.back().isEmpty());
    }

    @Test
    void clearForgetsEverything() {
        Navigation<String> nav = new Navigation<>(8);
        nav.open("a");
        nav.open("b");
        nav.clear();
        assertNull(nav.current());
        assertFalse(nav.canGoBack());
    }

    @Test
    void invalidArgumentsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Navigation<String>(0));
        assertThrows(NullPointerException.class, () -> new Navigation<String>(1).open(null));
    }

    @Test
    void valueObjectsAreRecognisedAsTheSameMenu() {
        record Detail(String weapon) {}
        Navigation<Detail> nav = new Navigation<>(8);
        nav.open(new Detail("sword"));
        nav.open(new Detail("axe"));
        nav.open(new Detail("sword")); // equal to the first one: a return
        assertEquals(0, nav.historySize());
        assertEquals(new Detail("sword"), nav.current());
    }
}
