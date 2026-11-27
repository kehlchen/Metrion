package dev.kehlchen.metrion.core.bridge;

import dev.kehlchen.metrion.api.ActivationResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Binary protocol between Metrion and a future client mod, version 1. Small fixed messages, big-endian.
 *
 * <pre>
 * client -> server   HELLO             0x01 | version u8
 *                    ULTIMATE_REQUEST  0x02 | requestId i32
 * server -> client   HELLO_ACK         0x81 | version u8 | key (u8 length, UTF-8)
 *                    ULTIMATE_RESULT   0x82 | requestId i32 | code u8
 * </pre>
 *
 * The player is always taken from the connection, never from a payload. Result codes are fixed numbers and do not
 * depend on the order of the Java enum.
 */
public final class BridgeProtocol {

    public static final int VERSION = 1;
    /** Largest accepted client message; anything longer is rejected before parsing. */
    public static final int MAX_CLIENT_MESSAGE = 16;

    private static final int HELLO = 0x01;
    private static final int ULTIMATE_REQUEST = 0x02;
    private static final int HELLO_ACK = 0x81;
    private static final int ULTIMATE_RESULT = 0x82;

    public sealed interface ClientMessage permits Hello, UltimateRequest {}

    public record Hello(int version) implements ClientMessage {}

    public record UltimateRequest(int requestId) implements ClientMessage {}

    /** The payload is not a valid client message. */
    public static final class ProtocolException extends Exception {
        private static final long serialVersionUID = 1L;

        ProtocolException(String message) {
            super(message);
        }
    }

    private BridgeProtocol() {}

    public static ClientMessage decode(byte[] payload) throws ProtocolException {
        if (payload == null || payload.length == 0) {
            throw new ProtocolException("empty message");
        }
        if (payload.length > MAX_CLIENT_MESSAGE) {
            throw new ProtocolException("message too long (" + payload.length + " bytes)");
        }
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
            int type = in.readUnsignedByte();
            ClientMessage message = switch (type) {
                case HELLO -> new Hello(in.readUnsignedByte());
                case ULTIMATE_REQUEST -> new UltimateRequest(in.readInt());
                default -> throw new ProtocolException("unknown message type " + type);
            };
            if (in.available() != 0) {
                throw new ProtocolException("unexpected trailing bytes");
            }
            return message;
        } catch (IOException e) {
            throw new ProtocolException("message is too short");
        }
    }

    public static byte[] encodeHelloAck(String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length > 255) {
            throw new IllegalArgumentException("key is too long");
        }
        return write(out -> {
            out.writeByte(HELLO_ACK);
            out.writeByte(VERSION);
            out.writeByte(keyBytes.length);
            out.write(keyBytes);
        });
    }

    public static byte[] encodeUltimateResult(int requestId, ActivationResult result) {
        return write(out -> {
            out.writeByte(ULTIMATE_RESULT);
            out.writeInt(requestId);
            out.writeByte(codeOf(result));
        });
    }

    /** 0 means success; failures have fixed numbers. */
    public static int codeOf(ActivationResult result) {
        if (result.success()) return 0;
        return switch (result.failure().get()) {
            case MODULE_DISABLED -> 1;
            case PLAYER_NOT_LOADED -> 2;
            case NO_WEAPON_SELECTED -> 3;
            case ABILITY_UNAVAILABLE -> 4;
            case NOT_UNLOCKED -> 5;
            case STRENGTH_TOO_LOW -> 6;
            case ALREADY_ACTIVE -> 7;
            case ON_COOLDOWN -> 8;
            case CONDITION_NOT_MET -> 9;
            case CANCELLED -> 10;
            case ERROR -> 11;
        };
    }

    private interface Writer {
        void write(DataOutputStream out) throws IOException;
    }

    private static byte[] write(Writer writer) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            writer.write(out);
        } catch (IOException e) {
            throw new IllegalStateException("writing to memory cannot fail", e);
        }
        return bytes.toByteArray();
    }
}
