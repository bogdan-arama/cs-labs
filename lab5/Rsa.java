package lab5;

import java.math.BigInteger;
import java.security.SecureRandom;

/** RSA: key generation, encryption c = m^e mod n and decryption m = c^d mod n. */
public final class Rsa {
    public static final BigInteger E = BigInteger.valueOf(65537);

    /** p, q: the secret primes; n = pq; phi = (p-1)(q-1); e public exponent; d = e^-1 mod phi. */
    public record KeyPair(BigInteger p, BigInteger q, BigInteger n, BigInteger phi, BigInteger e, BigInteger d) {
    }

    private Rsa() {
    }

    /**
     * Generates two different primes of modulusBits/2 bits each. A product of two such primes has
     * modulusBits - 1 or modulusBits bits, so the pair is drawn again until n has exactly modulusBits bits
     * and gcd(e, phi) = 1.
     */
    public static KeyPair generate(int modulusBits, SecureRandom random) {
        while (true) {
            BigInteger p = BigInteger.probablePrime(modulusBits / 2, random);
            BigInteger q = BigInteger.probablePrime(modulusBits / 2, random);
            if (p.equals(q)) continue;

            BigInteger n = p.multiply(q);
            if (n.bitLength() != modulusBits) continue;

            BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
            if (!E.gcd(phi).equals(BigInteger.ONE)) continue;

            BigInteger d = E.modInverse(phi);
            return new KeyPair(p, q, n, phi, E, d);
        }
    }

    public static BigInteger encrypt(BigInteger m, KeyPair key) {
        if (m.signum() < 0 || m.compareTo(key.n()) >= 0) {
            throw new IllegalArgumentException("The message number must satisfy 0 <= m < n.");
        }
        return m.modPow(key.e(), key.n());
    }

    public static BigInteger decrypt(BigInteger c, KeyPair key) {
        return c.modPow(key.d(), key.n());
    }
}
