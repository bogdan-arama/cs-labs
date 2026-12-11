package lab4;

/**
 * Tables of the DES key schedule from FIPS 46-3. Only PC-1 is needed for Task 2.1;
 * the shift schedule is kept so that C0 and D0 can be shown as the starting point
 * of the round keys.
 */
public final class DesTables {
    private DesTables() {
    }

    /**
     * Permuted Choice 1. Entry i (counted from 0) is the position, numbered from 1, of the key
     * bit that becomes bit i + 1 of K+. The parity bits 8, 16, ..., 64 do not appear.
     */
    public static final int[] PC1 = {
            57, 49, 41, 33, 25, 17, 9,
            1, 58, 50, 42, 34, 26, 18,
            10, 2, 59, 51, 43, 35, 27,
            19, 11, 3, 60, 52, 44, 36,
            63, 55, 47, 39, 31, 23, 15,
            7, 62, 54, 46, 38, 30, 22,
            14, 6, 61, 53, 45, 37, 29,
            21, 13, 5, 28, 20, 12, 4
    };

    /** PC-1 is printed in 8 rows of 7 entries, as in the standard. */
    public static final int PC1_COLUMNS = 7;

    /** Number of left shifts of C and D before each of the 16 rounds. */
    public static final int[] SHIFTS = {1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1};
}
