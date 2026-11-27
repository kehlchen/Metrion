package dev.kehlchen.metrion.core.config;

import java.util.List;

/** Thrown when config.yml contains invalid values. Carries every problem found, not only the first. */
@SuppressWarnings("serial")
public final class ConfigException extends Exception {

    private static final long serialVersionUID = 1L;

    private final List<String> errors;

    public ConfigException(List<String> errors) {
        super("Invalid configuration: " + String.join("; ", errors));
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() {
        return errors;
    }
}
