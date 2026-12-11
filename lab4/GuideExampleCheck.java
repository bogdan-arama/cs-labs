package lab4;

/**
 * Checks PC-1 on the classic worked example of DES (J. O. Grabbe, "The DES Algorithm
 * Illustrated", also used in the course materials): K = 133457799BBCDFF1.
 */
public class GuideExampleCheck {
    private static final String KEY = "133457799BBCDFF1";
    private static final String EXPECTED_K_PLUS =
            "1111000" + "0110011" + "0010101" + "0101111" + "0101010" + "1011001" + "1001111" + "0001111";
    private static final String EXPECTED_C0 = "1111000011001100101010101111";
    private static final String EXPECTED_D0 = "0101010101100110011110001111";

    public static void main(String[] args) {
        DesKey key = DesKey.fromHex(KEY);
        System.out.println("K            = " + DesKey.group(key.keyBits(), 8));
        System.out.println("K+           = " + DesKey.group(key.permuted(), 7));
        System.out.println("K+ matches   : " + key.permuted().equals(EXPECTED_K_PLUS));
        System.out.println("C0 matches   : " + key.c0().equals(EXPECTED_C0));
        System.out.println("D0 matches   : " + key.d0().equals(EXPECTED_D0));
    }
}
