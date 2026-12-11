package lab6;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * MD4 message digest (RFC 1320). The JDK does not provide MD4 through MessageDigest,
 * so it is implemented here and checked against the test suite of the RFC (option 3).
 */
public final class Md4 {
    private Md4() {
    }

    public static byte[] digest(byte[] message) {
        // Padding: a 1 bit, zeros up to 56 mod 64 bytes, then the length in bits (64 bits, little-endian)
        int padded = ((message.length + 8) / 64 + 1) * 64;
        ByteBuffer buffer = ByteBuffer.allocate(padded).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(message);
        buffer.put((byte) 0x80);
        buffer.putLong(padded - 8, (long) message.length * 8);

        int a = 0x67452301;
        int b = 0xefcdab89;
        int c = 0x98badcfe;
        int d = 0x10325476;
        int[] x = new int[16];

        for (int block = 0; block < padded; block += 64) {
            for (int i = 0; i < 16; i++) {
                x[i] = buffer.getInt(block + 4 * i);
            }
            int aa = a, bb = b, cc = c, dd = d;

            // Round 1: F(x, y, z) = (x & y) | (~x & z)
            int[] r1 = {3, 7, 11, 19};
            for (int i = 0; i < 16; i++) {
                int t = a + ((b & c) | (~b & d)) + x[i];
                a = d; d = c; c = b;
                b = Integer.rotateLeft(t, r1[i % 4]);
            }

            // Round 2: G(x, y, z) = (x & y) | (x & z) | (y & z), constant 0x5A827999
            int[] r2 = {3, 5, 9, 13};
            for (int i = 0; i < 16; i++) {
                int k = (i % 4) * 4 + i / 4;
                int t = a + ((b & c) | (b & d) | (c & d)) + x[k] + 0x5A827999;
                a = d; d = c; c = b;
                b = Integer.rotateLeft(t, r2[i % 4]);
            }

            // Round 3: H(x, y, z) = x ^ y ^ z, constant 0x6ED9EBA1
            int[] r3 = {3, 9, 11, 15};
            int[] order = {0, 8, 4, 12, 2, 10, 6, 14, 1, 9, 5, 13, 3, 11, 7, 15};
            for (int i = 0; i < 16; i++) {
                int t = a + (b ^ c ^ d) + x[order[i]] + 0x6ED9EBA1;
                a = d; d = c; c = b;
                b = Integer.rotateLeft(t, r3[i % 4]);
            }

            a += aa;
            b += bb;
            c += cc;
            d += dd;
        }

        return ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(a).putInt(b).putInt(c).putInt(d).array();
    }
}
