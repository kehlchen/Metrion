package dev.kehlchen.metrion.core.time;

/** Source of the current time in epoch milliseconds. Replaceable in tests. */
@FunctionalInterface
public interface TimeSource {

    TimeSource SYSTEM = System::currentTimeMillis;

    long nowMillis();
}
