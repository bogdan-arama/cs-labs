package lab6;

import java.math.BigInteger;
import java.security.SecureRandom;

/**
 * RSA signature of a hash value h: s = h^d mod n. Verification recomputes h from the
 * received message and compares it with s^e mod n.
 */
public final class RsaSignature {
    public static final BigInteger E = BigInteger.valueOf(65537);

    public record KeyPair(BigInteger p, BigInteger q, BigInteger n, BigInteger phi, BigInteger e, BigInteger d) {
    }

    private RsaSignature() {
    }

    /** Two primes of modulusBits/2 bits, drawn again until n has exactly modulusBits bits and gcd(e, phi) = 1. */
    public static KeyPair generate(int modulusBits, SecureRandom random) {
        while (true) {
            BigInteger p = BigInteger.probablePrime(modulusBits / 2, random);
            BigInteger q = BigInteger.probablePrime(modulusBits / 2, random);
            if (p.equals(q)) continue;

            BigInteger n = p.multiply(q);
            if (n.bitLength() != modulusBits) continue;

            BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
            if (!E.gcd(phi).equals(BigInteger.ONE)) continue;

            return new KeyPair(p, q, n, phi, E, E.modInverse(phi));
        }
    }

    public static BigInteger sign(BigInteger h, KeyPair key) {
        if (h.compareTo(key.n()) >= 0) {
            throw new IllegalArgumentException("The hash must be smaller than n.");
        }
        return h.modPow(key.d(), key.n());
    }

    /** Returns s^e mod n, the hash value recovered from the signature. */
    public static BigInteger recover(BigInteger s, BigInteger e, BigInteger n) {
        return s.modPow(e, n);
    }

    public static boolean verify(BigInteger h, BigInteger s, BigInteger e, BigInteger n) {
        return s.signum() > 0 && s.compareTo(n) < 0 && recover(s, e, n).equals(h);
    }
}
