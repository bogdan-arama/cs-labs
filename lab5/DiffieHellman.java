package lab5;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Diffie-Hellman key exchange between Alisa and Bob in the group (p, g = 2), followed by the
 * derivation of a 256-bit AES key: K_AES = SHA-256(K), where K is the shared secret written
 * on 256 bytes (the length of p), and an AES-256-GCM message to check that both keys agree.
 */
public final class DiffieHellman {
    private static final BigInteger P = GroupParameters.P;
    private static final BigInteger G = GroupParameters.G;
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_IV_BYTES = 12;

    private DiffieHellman() {
    }

    public static BigInteger publicValue(BigInteger secret) {
        return G.modPow(secret, P);
    }

    public static BigInteger sharedSecret(BigInteger otherPublic, BigInteger ownSecret) {
        if (otherPublic.compareTo(BigInteger.ONE) <= 0 || otherPublic.compareTo(P.subtract(BigInteger.ONE)) >= 0) {
            throw new IllegalArgumentException("The public value must satisfy 1 < value < p - 1.");
        }
        return otherPublic.modPow(ownSecret, P);
    }

    public static byte[] aesKey(BigInteger shared) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(MessageCodec.toFixedBytes(shared, GroupParameters.BYTES));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public static byte[] newIv(SecureRandom random) {
        byte[] iv = new byte[GCM_IV_BYTES];
        random.nextBytes(iv);
        return iv;
    }

    public static byte[] encrypt(String text, byte[] key, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
    }

    public static String decrypt(byte[] ciphertext, byte[] key, byte[] iv) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
    }
}
