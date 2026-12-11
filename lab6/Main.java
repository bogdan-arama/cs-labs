package lab6;

import java.io.IOException;
import java.io.PrintStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Laboratory work no. 6: digital signatures of the message obtained in Laboratory work no. 2.
 * Task 2: RSA signature, n of 3072 bits, hash MD5. Task 3: ElGamal signature in the group
 * (p, g = 2) of the assignment, hash MD4. Every step is printed with its numbers.
 */
public class Main {
    private static final int RSA_BITS = 3072;
    private static final Path[] MESSAGE_FILES = {Path.of("lab6", "message.txt"), Path.of("message.txt")};

    private static final PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private static final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8.name());
    private static final SecureRandom random = new SecureRandom();

    public static void main(String[] args) {
        out.println("==========================================================");
        out.println("  LABORATORY WORK NO. 6: HASH FUNCTIONS AND DIGITAL SIGNATURES");
        out.println("  Variant k = 1: RSA + MD5 (task 2), ElGamal + MD4 (task 3)");
        out.println("==========================================================");

        try {
            while (true) {
                out.println("\nSelect Operation:");
                out.println("1. RSA signature with MD5 (task 2)");
                out.println("2. ElGamal signature with MD4 (task 3)");
                out.println("3. Check MD4 and MD5 on the test vectors of RFC 1320 / RFC 1321");
                out.println("0. Exit");
                out.print("Choice: ");

                switch (readLine().trim()) {
                    case "0" -> {
                        out.println("Exiting application.");
                        return;
                    }
                    case "1" -> runRsa();
                    case "2" -> runElGamal();
                    case "3" -> HashSelfTest.run(out);
                    default -> out.println("[Error] Invalid option. Please enter 0, 1, 2 or 3.");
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

    /** Empty input selects the message of Laboratory work no. 2; anything else is signed as typed. */
    private static String readMessage() {
        while (true) {
            out.print("Message ([Enter] = plaintext of Lab 2 from message.txt, or type a message): ");
            String input = readLine();
            if (!input.isEmpty()) return input;

            for (Path file : MESSAGE_FILES) {
                if (Files.isRegularFile(file)) {
                    try {
                        return Files.readString(file, StandardCharsets.UTF_8);
                    } catch (IOException e) {
                        out.println("[Error] Cannot read " + file + ": " + e.getMessage());
                    }
                }
            }
            out.println("[Error] message.txt not found. Run the program from the repository root or from lab6.");
        }
    }

    private static byte[] describeMessage(String message) {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        String preview = message.length() > 90 ? message.substring(0, 90) + "..." : message;
        out.println("\n[Message] m = \"" + preview + "\"");
        out.println("[Message] " + message.length() + " characters, " + bytes.length + " bytes in UTF-8");
        return bytes;
    }

    private static BigInteger hash(HashFunction function, byte[] bytes, String label) {
        byte[] digest = function.digest(bytes);
        BigInteger h = HashFunction.toNumber(digest);
        out.println(label + " = " + function.title() + "(" + (label.endsWith("'") ? "m'" : "m") + ")");
        out.println("   hex     = " + HashFunction.hex(digest) + "  (" + digest.length * 8 + " bits)");
        out.println("   decimal = " + h);
        return h;
    }

    /** The same message with its first letter or digit changed, to show that the signature detects it. */
    private static String tamper(String message) {
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isLetterOrDigit(c) && c < 127) {
                char replacement = c == 'z' ? 'a' : c == 'Z' ? 'A' : c == '9' ? '0' : (char) (c + 1);
                out.println("Changed message m': character " + (i + 1) + " '" + c + "' replaced by '"
                        + replacement + "', everything else unchanged.");
                return message.substring(0, i) + replacement + message.substring(i + 1);
            }
        }
        out.println("Changed message m': a '.' appended.");
        return message + ".";
    }

    private static void runRsa() {
        out.println("\n--- RSA digital signature, hash MD5 (task 2) ---");
        String message = readMessage();
        byte[] bytes = describeMessage(message);

        out.println("\n[Step 1] Key generation: primes p and q of " + RSA_BITS / 2 + " bits:");
        RsaSignature.KeyPair key = RsaSignature.generate(RSA_BITS, random);
        print("p", key.p());
        print("q", key.q());
        out.println("n = p * q:");
        print("n", key.n());
        out.println("n has " + key.n().bitLength() + " bits (required: at least " + RSA_BITS + ")");
        out.println("phi(n) = (p - 1)(q - 1):");
        print("phi(n)", key.phi());
        out.println("e = " + key.e() + ",  gcd(e, phi(n)) = " + key.e().gcd(key.phi()));
        out.println("d = e^-1 mod phi(n):");
        print("d", key.d());
        out.println("Check e * d mod phi(n) = " + key.e().multiply(key.d()).mod(key.phi()));
        out.println("Public key (e, n), private key (d, n).");

        out.println("\n[Step 2] The signer hashes the message:");
        BigInteger h = hash(HashFunction.MD5, bytes, "h");
        out.println("h < n: " + (h.compareTo(key.n()) < 0));

        out.println("\n[Step 3] Signature s = h^d mod n:");
        BigInteger s = RsaSignature.sign(h, key);
        print("s", s);
        out.println("The signer sends (m, s).");

        out.println("\n[Step 4] The verifier hashes the received message and computes s^e mod n:");
        BigInteger received = hash(HashFunction.MD5, bytes, "h'");
        BigInteger recovered = RsaSignature.recover(s, key.e(), key.n());
        out.println("s^e mod n = " + recovered);
        out.println("[Result] s^e mod n = h': " + recovered.equals(received) + "  -> signature "
                + (RsaSignature.verify(received, s, key.e(), key.n()) ? "VALID" : "INVALID"));

        out.println("\n[Step 5] Verification of a changed message with the same signature:");
        String changed = tamper(message);
        BigInteger changedHash = hash(HashFunction.MD5, changed.getBytes(StandardCharsets.UTF_8), "h'");
        out.println("[Result] s^e mod n = h': " + recovered.equals(changedHash) + "  -> signature "
                + (RsaSignature.verify(changedHash, s, key.e(), key.n()) ? "VALID" : "INVALID"));
    }

    private static void runElGamal() {
        out.println("\n--- ElGamal digital signature, hash MD4 (task 3) ---");
        String message = readMessage();
        byte[] bytes = describeMessage(message);
        BigInteger p = ElGamalSignature.P;

        out.println("\n[Step 1] Public parameters: p (" + p.bitLength() + " bits) and g = " + ElGamalSignature.G);
        out.println("p - 1 = 2q, q prime: " + p.subtract(BigInteger.ONE).shiftRight(1).isProbablePrime(64));

        out.println("\n[Step 2] Signer's keys: secret x random in [2, p - 2], public y = g^x mod p:");
        ElGamalSignature.KeyPair key = ElGamalSignature.generate(random);
        print("x", key.x());
        print("y", key.y());

        out.println("\n[Step 3] The signer hashes the message:");
        BigInteger h = hash(HashFunction.MD4, bytes, "h");

        out.println("\n[Step 4] Random k in [2, p - 2] with gcd(k, p - 1) = 1:");
        ElGamalSignature.Signature sig = ElGamalSignature.sign(h, key.x(), random);
        print("k", sig.k());
        out.println("gcd(k, p - 1) = " + sig.k().gcd(ElGamalSignature.P_MINUS_1)
                + "  (values of k drawn: " + sig.attempts() + ")");
        out.println("k^-1 mod (p - 1):");
        print("k^-1", sig.kInverse());

        out.println("\n[Step 5] Signature (r, s):");
        out.println("r = g^k mod p:");
        print("r", sig.r());
        out.println("s = (h - x * r) * k^-1 mod (p - 1):");
        print("s", sig.s());
        out.println("The signer sends (m, r, s).");

        out.println("\n[Step 6] The verifier hashes the received message and checks g^h' = y^r * r^s (mod p):");
        BigInteger received = hash(HashFunction.MD4, bytes, "h'");
        out.println("0 < r < p: " + (sig.r().signum() > 0 && sig.r().compareTo(p) < 0)
                + ",  0 < s < p - 1: " + (sig.s().signum() > 0 && sig.s().compareTo(ElGamalSignature.P_MINUS_1) < 0));
        BigInteger left = ElGamalSignature.left(received);
        BigInteger right = ElGamalSignature.right(key.y(), sig.r(), sig.s());
        out.println("g^h' mod p:");
        print("v1", left);
        out.println("y^r * r^s mod p:");
        print("v2", right);
        out.println("[Result] v1 = v2: " + left.equals(right) + "  -> signature "
                + (ElGamalSignature.verify(received, key.y(), sig.r(), sig.s()) ? "VALID" : "INVALID"));

        out.println("\n[Step 7] Verification of a changed message with the same signature:");
        String changed = tamper(message);
        BigInteger changedHash = hash(HashFunction.MD4, changed.getBytes(StandardCharsets.UTF_8), "h'");
        BigInteger changedLeft = ElGamalSignature.left(changedHash);
        out.println("g^h' mod p:");
        print("v1", changedLeft);
        out.println("[Result] v1 = v2: " + changedLeft.equals(right) + "  -> signature "
                + (ElGamalSignature.verify(changedHash, key.y(), sig.r(), sig.s()) ? "VALID" : "INVALID"));
    }

    private static void print(String name, BigInteger value) {
        out.println(name + " = " + value + "  [" + value.toString().length() + " digits]");
    }
}
