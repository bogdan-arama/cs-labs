package lab6;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

/** Checks MD4 (own implementation) and MD5 (JDK) on the test suites of RFC 1320 and RFC 1321. */
public final class HashSelfTest {
    private static final String[] INPUTS = {
            "",
            "a",
            "abc",
            "message digest",
            "abcdefghijklmnopqrstuvwxyz",
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789",
            "12345678901234567890123456789012345678901234567890123456789012345678901234567890"
    };

    private static final String[] MD4_EXPECTED = {
            "31d6cfe0d16ae931b73c59d7e0c089c0",
            "bde52cb31de33e46245e05fbdbd6fb24",
            "a448017aaf21d8525fc10ae87aa6729d",
            "d9130a8164549fe818874806e1c7014b",
            "d79e1c308aa5bbcdeea8ed63df412da9",
            "043f8582f241db351ce627e153e7f0e4",
            "e33b4ddc9c38f2199c3e7b164fcc0536"
    };

    private static final String[] MD5_EXPECTED = {
            "d41d8cd98f00b204e9800998ecf8427e",
            "0cc175b9c0f1b6a831c399e269772661",
            "900150983cd24fb0d6963f7d28e17f72",
            "f96b697d7cb7938d525a2f31aaf161d0",
            "c3fcd3d76192e4007dfb496cca67e13b",
            "d174ab98d277d9f5a5611c2c9f419d9f",
            "57edf4a22be3c955ac49da2e2107b67a"
    };

    private HashSelfTest() {
    }

    public static void run(PrintStream out) {
        out.println("\n--- Test suites of RFC 1320 (MD4) and RFC 1321 (MD5) ---");
        int passed = 0;
        for (int i = 0; i < INPUTS.length; i++) {
            byte[] bytes = INPUTS[i].getBytes(StandardCharsets.US_ASCII);
            String md4 = HashFunction.hex(HashFunction.MD4.digest(bytes));
            String md5 = HashFunction.hex(HashFunction.MD5.digest(bytes));
            boolean ok4 = md4.equals(MD4_EXPECTED[i]);
            boolean ok5 = md5.equals(MD5_EXPECTED[i]);
            if (ok4) passed++;
            if (ok5) passed++;
            String label = INPUTS[i].length() > 30 ? INPUTS[i].substring(0, 27) + "..." : INPUTS[i];
            out.printf("%-32s MD4 %s %s%n", "\"" + label + "\"", md4, ok4 ? "OK" : "FAIL");
            out.printf("%-32s MD5 %s %s%n", "", md5, ok5 ? "OK" : "FAIL");
        }
        out.println("[Result] " + passed + " of " + 2 * INPUTS.length + " digests match the RFCs.");
    }
}
