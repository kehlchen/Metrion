package dev.kehlchen.metrion.command;

import java.util.List;

/** Outcome of /metrion reload. {@code restartRequired} lists settings that only apply after a restart. */
public record ReloadResult(boolean ok, String error, List<String> restartRequired) {

    public static ReloadResult success(List<String> restartRequired) {
        return new ReloadResult(true, "", List.copyOf(restartRequired));
    }

    public static ReloadResult failure(String error) {
        return new ReloadResult(false, error, List.of());
    }
}
