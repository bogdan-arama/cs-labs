package lab4;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Task 2.1 of Laboratory work no. 4 (n = 1, 1 mod 11 = 1): given the DES key of 8 characters,
 * determine K+ = PC-1(K). All tables and intermediate steps are printed.
 */
public class Main {
    private static final PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    private static final Scanner in = new Scanner(System.in, StandardCharsets.UTF_8.name());
    private static final SecureRandom random = new SecureRandom();

    public static void main(String[] args) {
        out.println("=====================================================");
        out.println("  LABORATORY WORK NO. 4: DES - KEY PERMUTATION PC-1");
        out.println("  Task 2.1: given the key (8 characters), find K+");
        out.println("=====================================================");

        try {
            while (true) {
                out.println("\nSelect Operation:");
                out.println("1. Enter the key (8 characters)");
                out.println("2. Generate a random key");
                out.println("3. Enter the key in hexadecimal (16 digits)");
                out.println("4. Show table PC-1");
                out.println("0. Exit");
                out.print("Choice: ");

                String choice = readLine().trim();

                switch (choice) {
                    case "0" -> {
                        out.println("Exiting application.");
                        return;
                    }
                    case "1" -> computeKPlus(readTextKey());
                    case "2" -> computeKPlus(randomKey());
                    case "3" -> computeKPlus(readHexKey());
                    case "4" -> printPc1();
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

    private static DesKey readTextKey() {
        while (true) {
            out.print("Enter key (" + DesKey.KEY_CHARS + " ASCII characters): ");
            String input = readLine();
            try {
                return DesKey.fromText(input);
            } catch (IllegalArgumentException e) {
                out.println("[Error] " + e.getMessage());
            }
        }
    }

    private static DesKey readHexKey() {
        while (true) {
            out.print("Enter key (16 hex digits): ");
            String input = readLine();
            try {
                return DesKey.fromHex(input);
            } catch (IllegalArgumentException e) {
                out.println("[Error] " + e.getMessage());
            }
        }
    }

    /** 8 random printable ASCII characters without the space, codes 33..126. */
    private static DesKey randomKey() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < DesKey.KEY_CHARS; i++) {
            sb.append((char) ('!' + random.nextInt('~' - '!' + 1)));
        }
        out.println("[Generated key]: " + sb);
        return DesKey.fromText(sb.toString());
    }

    private static void computeKPlus(DesKey key) {
        out.println("\n--- Step 1. Key characters -> ASCII codes -> bits ---");
        out.println(" #  Char  Dec  Hex  Binary    Bits of K  Parity bit");
        for (int i = 0; i < DesKey.KEY_CHARS; i++) {
            int b = key.byteAt(i);
            String ch = b >= 32 && b <= 126 ? "'" + (char) b + "'" : " - ";
            String binary = String.format("%8s", Integer.toBinaryString(b)).replace(' ', '0');
            out.printf(" %d  %-4s  %3d  %02X   %s  %2d..%2d     K[%2d] = %d%n",
                    i + 1, ch, b, b, binary, 8 * i + 1, 8 * i + 8, 8 * i + 8, key.bit(8 * i + 8));
        }

        out.println("\n--- Step 2. The 64-bit key K (bits numbered 1..64, left to right) ---");
        out.println("K (hex) = " + key.keyHex());
        out.println("K (bin) = " + DesKey.group(key.keyBits(), 8));
        out.println("          bits 1-8  9-16     17-24    25-32    33-40    41-48    49-56    57-64");

        out.println("\n--- Step 3. Parity bits ---");
        out.println("Bits 8, 16, 24, 32, 40, 48, 56, 64 are parity bits: PC-1 does not use them.");
        StringBuilder parity = new StringBuilder();
        for (int p = 8; p <= DesKey.KEY_BITS; p += 8) {
            parity.append("K[").append(p).append("]=").append(key.bit(p)).append(' ');
        }
        out.println("Dropped: " + parity.toString().trim());
        out.println("The remaining 56 bits are the effective key.");

        out.println("\n--- Step 4. Table PC-1 (" + DesTables.PC1.length / DesTables.PC1_COLUMNS + " rows x "
                + DesTables.PC1_COLUMNS + ") ---");
        printPc1Table();

        out.println("\n--- Step 5. Applying PC-1: K+[i] = K[PC-1[i]] ---");
        for (int row = 0; row < DesTables.PC1.length / DesTables.PC1_COLUMNS; row++) {
            int first = row * DesTables.PC1_COLUMNS + 1;
            int last = first + DesTables.PC1_COLUMNS - 1;
            StringBuilder sources = new StringBuilder();
            StringBuilder values = new StringBuilder();
            for (int i = first; i <= last; i++) {
                sources.append(String.format("K[%2d] ", DesTables.PC1[i - 1]));
                values.append(key.permutedBit(i)).append(' ');
            }
            out.printf("K+[%2d..%2d] = %s= %s%n", first, last, sources, values.toString().trim());
        }

        out.println("\n--- Step 6. Result ---");
        out.println("K+ (56 bits) = " + DesKey.group(key.permuted(), 7));
        out.println("K+ (hex)     = " + key.permutedHex());
        out.println("C0 (bits 1-28 of K+)  = " + DesKey.group(key.c0(), 7));
        out.println("D0 (bits 29-56 of K+) = " + DesKey.group(key.d0(), 7));
        out.println("[Info] C0 and D0 are shifted left by " + shiftsText()
                + " positions to obtain C1D1 ... C16D16, and PC-2 gives the round keys K1 ... K16.");
    }

    private static String shiftsText() {
        StringBuilder sb = new StringBuilder();
        for (int s : DesTables.SHIFTS) {
            if (sb.length() > 0) sb.append(',');
            sb.append(s);
        }
        return sb.toString();
    }

    private static void printPc1() {
        out.println("\n--- Table PC-1 ---");
        printPc1Table();
    }

    private static void printPc1Table() {
        for (int i = 0; i < DesTables.PC1.length; i++) {
            out.printf("%4d", DesTables.PC1[i]);
            if ((i + 1) % DesTables.PC1_COLUMNS == 0) out.println();
        }
    }
}
