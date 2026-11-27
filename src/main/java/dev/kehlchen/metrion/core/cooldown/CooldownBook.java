package dev.kehlchen.metrion.core.cooldown;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * All cooldowns of one player, stored as absolute expiry timestamps. Pure data logic, no scheduler per cooldown.
 * Not thread-safe; used on the main thread only.
 */
public final class CooldownBook {

    private final Map<String, Long> expiry = new HashMap<>();

    public static CooldownBook of(Map<String, Long> stored) {
        CooldownBook book = new CooldownBook();
        book.expiry.putAll(stored);
        return book;
    }

    /** Starts (or restarts) the cooldown and returns its absolute expiry time. */
    public long start(CooldownId id, long nowMillis, long durationMillis) {
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("Cooldown duration must be positive (was " + durationMillis + ")");
        }
        long end = Math.addExact(nowMillis, durationMillis);
        expiry.put(id.value(), end);
        return end;
    }

    public boolean isActive(CooldownId id, long nowMillis) {
        Long end = expiry.get(id.value());
        return end != null && end > nowMillis;
    }

    public long remainingMillis(CooldownId id, long nowMillis) {
        Long end = expiry.get(id.value());
        return end == null ? 0 : Math.max(0, end - nowMillis);
    }

    /** @return true when an entry existed */
    public boolean clear(CooldownId id) {
        return expiry.remove(id.value()) != null;
    }

    public List<CooldownId> activeIds(long nowMillis) {
        List<CooldownId> result = new ArrayList<>();
        expiry.forEach((id, end) -> {
            if (end > nowMillis) result.add(new CooldownId(id));
        });
        result.sort((a, b) -> a.value().compareTo(b.value()));
        return result;
    }

    /** Removes expired entries and returns their ids. */
    public List<CooldownId> purgeExpired(long nowMillis) {
        List<CooldownId> removed = new ArrayList<>();
        expiry.entrySet().removeIf(e -> {
            boolean expired = e.getValue() <= nowMillis;
            if (expired) removed.add(new CooldownId(e.getKey()));
            return expired;
        });
        return removed;
    }

    public Map<String, Long> snapshot() {
        return Map.copyOf(expiry);
    }
}
