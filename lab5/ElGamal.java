package lab5;

import java.math.BigInteger;
import java.security.SecureRandom;

/**
 * ElGamal encryption in the group of the assignment (p, g = 2).
 * Keys: secret x, public y = g^x mod p. Encryption with a fresh random k:
 * a = g^k mod p, b = m * y^k mod p. Decryption: m = b * (a^x)^-1 mod p.
 */
public final class ElGamal {
    private static final BigInteger P = GroupParameters.P;
    private static final BigInteger G = GroupParameters.G;

    public record KeyPair(BigInteger x, BigInteger y) {
    }

    public record Ciphertext(BigInteger k, BigInteger a, BigInteger b) {
    }

    private ElGamal() {
    }

    /** Uniform random integer in [2, p - 2]. */
    public static BigInteger randomExponent(SecureRandom random) {
        BigInteger upper = P.subtract(BigInteger.valueOf(3)); // number of values in [2, p-2] is p-3
        BigInteger r;
        do {
            r = new BigInteger(P.bitLength(), random);
        } while (r.compareTo(upper) >= 0);
        return r.add(BigInteger.TWO);
    }

    public static KeyPair generate(SecureRandom random) {
        BigInteger x = randomExponent(random);
        return new KeyPair(x, G.modPow(x, P));
    }

    public static Ciphertext encrypt(BigInteger m, BigInteger y, SecureRandom random) {
        if (m.signum() <= 0 || m.compareTo(P) >= 0) {
            throw new IllegalArgumentException("The message number must satisfy 0 < m < p.");
        }
        BigInteger k = randomExponent(random);
        BigInteger a = G.modPow(k, P);
        BigInteger b = m.multiply(y.modPow(k, P)).mod(P);
        return new Ciphertext(k, a, b);
    }

    /** s = a^x mod p is the shared mask; m = b * s^-1 mod p. */
    public static BigInteger mask(Ciphertext c, BigInteger x) {
        return c.a().modPow(x, P);
    }

    public static BigInteger decrypt(Ciphertext c, BigInteger x) {
        return c.b().multiply(mask(c, x).modInverse(P)).mod(P);
    }
}
