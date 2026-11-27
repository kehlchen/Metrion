package dev.kehlchen.metrion.api;

/**
 * Where an Ultimate activation request came from. All sources go through the same validation.
 *
 * @since 0.4
 */
public enum ActivationSource {
    COMMAND,
    API,
    MOD_BRIDGE
}
