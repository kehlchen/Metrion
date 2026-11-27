package dev.kehlchen.metrion.core.unlock;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Materials that are consumed once to unlock an ability. Keys are upper-case Bukkit material names, values the
 * required amounts. The names are checked against the server's materials when the {@code unlock} module starts.
 */
public record Recipe(Map<String, Integer> materials) {

    public Recipe {
        if (materials.isEmpty()) {
            throw new IllegalArgumentException("A recipe needs at least one material");
        }
        Map<String, Integer> copy = new LinkedHashMap<>();
        materials.forEach((material, amount) -> {
            if (amount == null || amount < 1) {
                throw new IllegalArgumentException("Amount of " + material + " must be at least 1");
            }
            copy.put(material, amount);
        });
        materials = Collections.unmodifiableMap(copy);
    }

    public static Recipe of(Object... pairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], (Integer) pairs[i + 1]);
        }
        return new Recipe(map);
    }
}
