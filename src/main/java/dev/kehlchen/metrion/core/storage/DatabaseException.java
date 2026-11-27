package dev.kehlchen.metrion.core.storage;

/** Unchecked wrapper for database failures that callers cannot reasonably recover from locally. */
public final class DatabaseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
