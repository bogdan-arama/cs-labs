package lab5;

import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Laboratory work no. 5: RSA (task 2.1), ElGamal (task 2.2) and the Diffie-Hellman key exchange
 * for AES-256 (task 3). Every step of the algorithms is printed with the numbers it produced.
 */
public class Main {
    private static final String DEFAULT_MESSAGE = "Bogdan Arama";
    private static final int RSA_BITS = 2048;

    private static final PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private static final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8.name());
    private static final SecureRandom random = new SecureRandom();

    public static void main(String[] args) {
        out.println("=========================================================");
        out.println("  LABORATORY WORK NO. 5: PUBLIC KEY CRYPTOGRAPHY");
        out.println("  RSA, ElGamal, Diffie-Hellman (AES-256 key agreement)");
        out.println("=========================================================");

        try {
            while (true) {
                out.println("\nSelect Operation:");
                out.println("1. RSA encryption and decryption (task 2.1)");
                out.println("2. ElGamal encryption and decryption (task 2.2)");
                out.println("3. Diffie-Hellman key exchange for AES-256 (task 3)");
                out.println("4. Check the parameters p and g");
                out.println("0. Exit");
                out.print("Choice: ");

                switch (readLine().trim()) {
                    case "0" -> {
                        out.println("Exiting application.");
                        return;
                    }
                    case "1" -> runRsa();
                    case "2" -> runElGamal();
                    case "3" -> runDiffieHellman();
                    case "4" -> checkParameters();
                    default -> out.println("[Error] Invalid option. Please enter 0, 1, 2, 3 or 4.");
                }
            }
        } catch (NoSuchElementException e) {
            out.println("\nInput closed. Exiting application.");
        }
    }

    private static String readLine() {
        String line = in.nextLine();
        return line.endsWith("\r") ? line.substring(0, line.length() - 1) : line;
    }

    /** Reads the message; an empty line selects the default message (the author's name). */
    private static String readMessage() {
        while (true) {
            out.print("Enter message [" + DEFAULT_MESSAGE + "]: ");
            String input = readLine();
            if (input.isBlank()) input = DEFAULT_MESSAGE;
            try {
                MessageCodec.validate(input);
                return input;
            } catch (IllegalArgumentException e) {
                out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static BigInteger encodeMessage(String message) {
        BigInteger m = MessageCodec.toNumber(message);
        out.println("\n[Message] m (text)        = " + message);
        out.println("[Message] ASCII codes (hex) = " + MessageCodec.toHexCodes(message));
        out.println("[Message] m (hex)         = " + m.toString(16).toUpperCase());
        out.println("[Message] m (decimal)     = " + m);
        out.println("[Message] m has " + m.bitLength() + " bits");
        return m;
    }

    private static void runRsa() {
        out.println("\n--- RSA (task 2.1) ---");
        String message = readMessage();
        BigInteger m = encodeMessage(message);

        out.println("\n[Step 1] Two random primes p and q of " + RSA_BITS / 2 + " bits each:");
        Rsa.KeyPair key = Rsa.generate(RSA_BITS, random);
        print("p", key.p());
        print("q", key.q());

        out.println("\n[Step 2] Modulus n = p * q:");
        print("n", key.n());
        out.println("n has " + key.n().bitLength() + " bits (required: at least " + RSA_BITS + ")");

        out.println("\n[Step 3] Euler's function phi(n) = (p - 1)(q - 1):");
        print("phi(n)", key.phi());

        out.println("\n[Step 4] Public exponent e with gcd(e, phi(n)) = 1:");
        out.println("e = " + key.e() + ",  gcd(e, phi(n)) = " + key.e().gcd(key.phi()));

        out.println("\n[Step 5] Private exponent d = e^-1 mod phi(n):");
        print("d", key.d());
        out.println("Check e * d mod phi(n) = " + key.e().multiply(key.d()).mod(key.phi()));
        out.println("Public key (e, n), private key (d, n).");

        out.println("\n[Step 6] Encryption c = m^e mod n (m < n: " + (m.compareTo(key.n()) < 0) + "):");
        BigInteger c = Rsa.encrypt(m, key);
        print("c", c);

        out.println("\n[Step 7] Decryption m' = c^d mod n:");
        BigInteger decrypted = Rsa.decrypt(c, key);
        print("m'", decrypted);
        out.println("m' (hex)  = " + decrypted.toString(16).toUpperCase());
        out.println("m' (text) = " + MessageCodec.toText(decrypted));
        out.println("[Result] m' = m: " + decrypted.equals(m));
    }

    private static void runElGamal() {
        out.println("\n--- ElGamal (task 2.2) ---");
        String message = readMessage();
        BigInteger m = encodeMessage(message);
        BigInteger p = GroupParameters.P;

        out.println("\n[Step 1] Public parameters: p (" + p.bitLength() + " bits) and g = " + GroupParameters.G
                + " (option 4 checks them)");

        out.println("\n[Step 2] Bob's keys: secret x random in [2, p - 2], public y = g^x mod p:");
        ElGamal.KeyPair key = ElGamal.generate(random);
        print("x", key.x());
        print("y", key.y());

        out.println("\n[Step 3] Alisa encrypts with a fresh random k in [2, p - 2] (m < p: "
                + (m.compareTo(p) < 0) + "):");
        ElGamal.Ciphertext c = ElGamal.encrypt(m, key.y(), random);
        print("k", c.k());
        out.println("a = g^k mod p:");
        print("a", c.a());
        out.println("b = m * y^k mod p:");
        print("b", c.b());
        out.println("Ciphertext: the pair (a, b).");

        out.println("\n[Step 4] Bob decrypts: s = a^x mod p (equal to y^k mod p), m' = b * s^-1 mod p:");
        BigInteger s = ElGamal.mask(c, key.x());
        print("s", s);
        out.println("Check s = y^k mod p: " + s.equals(key.y().modPow(c.k(), p)));
        print("s^-1", s.modInverse(p));
        BigInteger decrypted = ElGamal.decrypt(c, key.x());
        print("m'", decrypted);
        out.println("m' (hex)  = " + decrypted.toString(16).toUpperCase());
        out.println("m' (text) = " + MessageCodec.toText(decrypted));
        out.println("[Result] m' = m: " + decrypted.equals(m));
    }

    private static void runDiffieHellman() {
        out.println("\n--- Diffie-Hellman key exchange, AES-256 (task 3) ---");
        BigInteger p = GroupParameters.P;
        out.println("[Step 1] Public parameters: p (" + p.bitLength() + " bits) and g = " + GroupParameters.G);

        out.println("\n[Step 2] Secret numbers chosen at random in [2, p - 2]:");
        BigInteger a = ElGamal.randomExponent(random);
        BigInteger b = ElGamal.randomExponent(random);
        print("a (Alisa)", a);
        print("b (Bob)", b);

        out.println("\n[Step 3] Public values sent over the open channel:");
        BigInteger publicA = DiffieHellman.publicValue(a);
        BigInteger publicB = DiffieHellman.publicValue(b);
        out.println("A = g^a mod p (Alisa -> Bob):");
        print("A", publicA);
        out.println("B = g^b mod p (Bob -> Alisa):");
        print("B", publicB);

        out.println("\n[Step 4] Each side computes the shared secret:");
        BigInteger keyAlisa = DiffieHellman.sharedSecret(publicB, a);
        BigInteger keyBob = DiffieHellman.sharedSecret(publicA, b);
        out.println("Alisa: K = B^a mod p:");
        print("K_Alisa", keyAlisa);
        out.println("Bob:   K = A^b mod p:");
        print("K_Bob", keyBob);
        out.println("[Result] K_Alisa = K_Bob: " + keyAlisa.equals(keyBob));

        out.println("\n[Step 5] AES-256 key = SHA-256(K written on " + GroupParameters.BYTES + " bytes):");
        byte[] aesAlisa = DiffieHellman.aesKey(keyAlisa);
        byte[] aesBob = DiffieHellman.aesKey(keyBob);
        out.println("K_AES (Alisa) = " + MessageCodec.hex(aesAlisa) + "  (" + aesAlisa.length * 8 + " bits)");
        out.println("K_AES (Bob)   = " + MessageCodec.hex(aesBob) + "  (" + aesBob.length * 8 + " bits)");

        out.println("\n[Step 6] Check: Alisa encrypts a message with AES-256-GCM, Bob decrypts it.");
        String message = readMessage();
        try {
            byte[] iv = DiffieHellman.newIv(random);
            byte[] encrypted = DiffieHellman.encrypt(message, aesAlisa, iv);
            String decrypted = DiffieHellman.decrypt(encrypted, aesBob, iv);
            out.println("IV         = " + MessageCodec.hex(iv));
            out.println("Ciphertext = " + MessageCodec.hex(encrypted) + "  (message + 16-byte tag)");
            out.println("Bob reads  = " + decrypted);
            out.println("[Result] Decrypted message equals the original: " + decrypted.equals(message));
        } catch (GeneralSecurityException e) {
            out.println("[Error] AES failed: " + e.getMessage());
        }
        out.println("[Info] An eavesdropper sees p, g, A and B, but computing K requires a or b "
                + "(the discrete logarithm problem).");
        Arrays.fill(aesAlisa, (byte) 0);
        Arrays.fill(aesBob, (byte) 0);
    }

    private static void checkParameters() {
        BigInteger p = GroupParameters.P;
        BigInteger q = GroupParameters.Q;
        out.println("\n--- Parameters of the assignment ---");
        print("p", p);
        out.println("p has " + p.bitLength() + " bits, g = " + GroupParameters.G);
        out.println("p is prime                 : " + p.isProbablePrime(128));
        out.println("q = (p - 1) / 2 is prime    : " + q.isProbablePrime(128) + "  (p is a safe prime)");
        out.println("g^q mod p = " + GroupParameters.G.modPow(q, p)
                + "  (g != 1 and q is prime, so g = 2 has order q: it generates the subgroup of order q)");
    }

    /** Prints a number together with its number of decimal digits. */
    private static void print(String name, BigInteger value) {
        out.println(name + " = " + value + "  [" + value.toString().length() + " digits]");
    }
}
