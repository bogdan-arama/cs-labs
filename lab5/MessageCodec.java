package lab5;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Converts a message to a number as required by the assignment: every character is replaced
 * by its ASCII code in hexadecimal, the hexadecimal digits are concatenated and the result
 * is read as one decimal number. "Bo" -> 42 6F -> 0x426F -> 17007.
 */
public final class MessageCodec {
    public static final int MAX_LENGTH = 200;

    private MessageCodec() {
    }

    public static void validate(String text) {
        Set<String> invalid = new LinkedHashSet<>();
        for (char c : text.toCharArray()) {
            if (c < ' ' || c > '~') {
                invalid.add(Character.isISOControl(c) || c < ' ' ? String.format("U+%04X", (int) c) : "'" + c + "'");
            }
        }
        if (!invalid.isEmpty()) {
            throw new IllegalArgumentException("Invalid characters: " + String.join(", ", invalid)
                    + ". Only ASCII characters 32-126 can be encoded (write Aramă as Arama).");
        }
        if (text.isEmpty() || text.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("The message must have 1 to " + MAX_LENGTH
                    + " characters. Provided length: " + text.length() + ".");
        }
    }

    /** "Bo" -> "42 6F" */
    public static String toHexCodes(String text) {
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(String.format("%02X", (int) c));
        }
        return sb.toString();
    }

    public static BigInteger toNumber(String text) {
        validate(text);
        return new BigInteger(1, text.getBytes(StandardCharsets.US_ASCII));
    }

    public static String toText(BigInteger number) {
        String hex = number.toString(16);
        if (hex.length() % 2 != 0) hex = "0" + hex;
        byte[] bytes = new byte[hex.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return new String(bytes, StandardCharsets.ISO_8859_1);
    }

    /** Big-endian bytes of exactly the given length, as needed to hash a group element. */
    public static byte[] toFixedBytes(BigInteger number, int length) {
        byte[] raw = number.toByteArray();
        byte[] fixed = new byte[length];
        int copy = Math.min(raw.length, length);
        System.arraycopy(raw, raw.length - copy, fixed, length - copy, copy);
        return fixed;
    }

    public static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xFF));
        return sb.toString();
    }
}
