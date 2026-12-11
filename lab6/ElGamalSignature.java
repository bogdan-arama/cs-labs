package lab6;

import java.math.BigInteger;
import java.security.SecureRandom;

/**
 * ElGamal signature in the group of the assignment (p, g = 2).
 * Keys: secret x, public y = g^x mod p.
 * Signing h with a fresh k, gcd(k, p - 1) = 1: r = g^k mod p, s = (h - x*r) * k^-1 mod (p - 1).
 * Verification: 0 < r < p, 0 < s < p - 1 and g^h = y^r * r^s (mod p).
 */
public final class ElGamalSignature {
    public static final BigInteger P = new BigInteger(
            "32317006071311007300153513477825163362488057133489075174588434139269806834136210002792056362640164"
            + "685458556357935330816928829023080573472625273554742461245741026202527916572972862706300325263428"
            + "213145766931414223654220941111348629991657478268034230553086349050635557712219187890332729569696"
            + "129743856241741236237225197346402691855797767976823014625397933058015226858730761197532436467475"
            + "855460715043896844940366130497697812854295958659597567051283852132784468522925504568272879113720"
            + "098931873959143374175837826000278034973198552060607533234122603254684088120031105907484281003994"
            + "966956119696956248629032338072839127039");
    public static final BigInteger G = BigInteger.TWO;
    public static final BigInteger P_MINUS_1 = P.subtract(BigInteger.ONE);

    public record KeyPair(BigInteger x, BigInteger y) {
    }

    /** k and its inverse are kept only to show the steps; a real signer destroys k after use. */
    public record Signature(BigInteger k, BigInteger kInverse, int attempts, BigInteger r, BigInteger s) {
    }

    private ElGamalSignature() {
    }

    /** Uniform random integer in [2, p - 2]. */
    public static BigInteger randomExponent(SecureRandom random) {
        BigInteger count = P.subtract(BigInteger.valueOf(3));
        BigInteger r;
        do {
            r = new BigInteger(P.bitLength(), random);
        } while (r.compareTo(count) >= 0);
        return r.add(BigInteger.TWO);
    }

    public static KeyPair generate(SecureRandom random) {
        BigInteger x = randomExponent(random);
        return new KeyPair(x, G.modPow(x, P));
    }

    public static Signature sign(BigInteger h, BigInteger x, SecureRandom random) {
        int attempts = 0;
        while (true) {
            attempts++;
            BigInteger k = randomExponent(random);
            if (!k.gcd(P_MINUS_1).equals(BigInteger.ONE)) continue; // k must be invertible mod p - 1

            BigInteger r = G.modPow(k, P);
            BigInteger kInverse = k.modInverse(P_MINUS_1);
            BigInteger s = h.subtract(x.multiply(r)).multiply(kInverse).mod(P_MINUS_1);
            if (s.signum() == 0) continue; // s = 0 is excluded by the scheme: it would mean h = x*r mod (p - 1)
            return new Signature(k, kInverse, attempts, r, s);
        }
    }

    /** Left side of the check: g^h mod p. */
    public static BigInteger left(BigInteger h) {
        return G.modPow(h, P);
    }

    /** Right side of the check: y^r * r^s mod p. */
    public static BigInteger right(BigInteger y, BigInteger r, BigInteger s) {
        return y.modPow(r, P).multiply(r.modPow(s, P)).mod(P);
    }

    public static boolean verify(BigInteger h, BigInteger y, BigInteger r, BigInteger s) {
        if (r.signum() <= 0 || r.compareTo(P) >= 0) return false;
        if (s.signum() <= 0 || s.compareTo(P_MINUS_1) >= 0) return false;
        return left(h).equals(right(y, r, s));
    }
}
