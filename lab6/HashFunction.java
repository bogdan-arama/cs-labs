package lab6;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * The two hash functions of the variant (k = 1, i = (1 mod 24) + 1 = 2):
 * MD5 for the RSA signature (task 2) and MD4 for the ElGamal signature (task 3).
 */
public enum HashFunction {
    MD5("MD5"),
    MD4("MD4");

    private final String title;

    HashFunction(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }

    public byte[] digest(byte[] message) {
        if (this == MD4) {
            return Md4.digest(message);
        }
        try {
            return MessageDigest.getInstance("MD5").digest(message);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 is not available", e);
        }
    }

    /** The hash read as a positive decimal number, as the assignment requires. */
    public static BigInteger toNumber(byte[] hash) {
        return new BigInteger(1, hash);
    }

    public static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xFF));
        return sb.toString();
    }
}
