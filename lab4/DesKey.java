package lab4;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * A 64-bit DES key and its permutation K+ = PC-1(K). Bits are stored one per array cell
 * and numbered from 1, as in the standard: bit 1 is the most significant bit of the first byte.
 */
public class DesKey {
    public static final int KEY_CHARS = 8;
    public static final int KEY_BITS = 64;
    public static final int PERMUTED_BITS = 56;

    private static final char FIRST_PRINTABLE = ' ';
    private static final char LAST_PRINTABLE = '~';

    private final byte[] bytes;
    private final int[] bits = new int[KEY_BITS + 1];       // bits[1..64]
    private final int[] permuted = new int[PERMUTED_BITS + 1]; // K+[1..56]

    private DesKey(byte[] bytes) {
        this.bytes = bytes.clone();
        for (int i = 0; i < KEY_BITS; i++) {
            bits[i + 1] = (bytes[i / 8] >> (7 - i % 8)) & 1;
        }
        for (int i = 0; i < PERMUTED_BITS; i++) {
            permuted[i + 1] = bits[DesTables.PC1[i]];
        }
    }

    /** Key given as 8 printable ASCII characters, each character giving one byte. */
    public static DesKey fromText(String text) {
        validateText(text);
        byte[] b = new byte[KEY_CHARS];
        for (int i = 0; i < KEY_CHARS; i++) {
            b[i] = (byte) text.charAt(i);
        }
        return new DesKey(b);
    }

    /** Key given as 16 hexadecimal digits (spaces are ignored). */
    public static DesKey fromHex(String hex) {
        String h = hex.replaceAll("\\s+", "");
        Set<String> invalid = new LinkedHashSet<>();
        for (char c : h.toCharArray()) {
            if (Character.digit(c, 16) < 0 || c > 'f') invalid.add("'" + c + "'");
        }
        if (!invalid.isEmpty()) {
            throw new IllegalArgumentException("Invalid hexadecimal digits: " + String.join(", ", invalid)
                    + ". Allowed: 0-9, A-F, a-f. Spaces are ignored.");
        }
        if (h.length() != 2 * KEY_CHARS) {
            throw new IllegalArgumentException("The key must have exactly 16 hexadecimal digits. Provided: "
                    + h.length() + ".");
        }
        byte[] b = new byte[KEY_CHARS];
        for (int i = 0; i < KEY_CHARS; i++) {
            b[i] = (byte) Integer.parseInt(h.substring(2 * i, 2 * i + 2), 16);
        }
        return new DesKey(b);
    }

    public static void validateText(String text) {
        Set<String> invalid = new LinkedHashSet<>();
        for (char c : text.toCharArray()) {
            if (c < FIRST_PRINTABLE || c > LAST_PRINTABLE) {
                invalid.add(c < FIRST_PRINTABLE || Character.isISOControl(c)
                        ? String.format("U+%04X", (int) c) : "'" + c + "'");
            }
        }
        if (!invalid.isEmpty()) {
            throw new IllegalArgumentException("Invalid characters: " + String.join(", ", invalid)
                    + ". Allowed: printable ASCII characters, codes 32-126 (letters, digits, punctuation, space).");
        }
        if (text.length() != KEY_CHARS) {
            throw new IllegalArgumentException("The key must have exactly " + KEY_CHARS
                    + " characters. Provided length: " + text.length() + ".");
        }
    }

    public int byteAt(int i) {
        return bytes[i] & 0xFF;
    }

    /** Bit of K, position 1..64. */
    public int bit(int position) {
        return bits[position];
    }

    /** Bit of K+, position 1..56. */
    public int permutedBit(int position) {
        return permuted[position];
    }

    /** K+ as 56 characters '0'/'1'. */
    public String permuted() {
        return range(permuted, 1, PERMUTED_BITS);
    }

    /** C0: the left 28 bits of K+. */
    public String c0() {
        return range(permuted, 1, PERMUTED_BITS / 2);
    }

    /** D0: the right 28 bits of K+. */
    public String d0() {
        return range(permuted, PERMUTED_BITS / 2 + 1, PERMUTED_BITS);
    }

    public String keyBits() {
        return range(bits, 1, KEY_BITS);
    }

    public String keyHex() {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }

    /** K+ as 14 hexadecimal digits (56 bits = 14 groups of 4). */
    public String permutedHex() {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= PERMUTED_BITS; i += 4) {
            sb.append(Integer.toHexString(Integer.parseInt(range(permuted, i, i + 3), 2)).toUpperCase());
        }
        return sb.toString();
    }

    private static String range(int[] source, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i <= to; i++) {
            sb.append(source[i]);
        }
        return sb.toString();
    }

    /** Splits a bit string into groups separated by a space. */
    public static String group(String bitString, int size) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bitString.length(); i += size) {
            if (i > 0) sb.append(' ');
            sb.append(bitString, i, Math.min(i + size, bitString.length()));
        }
        return sb.toString();
    }
}
