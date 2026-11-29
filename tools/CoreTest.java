package mx.jorge.codt1;

public final class CoreTest {
    public static void main(String[] args) {
        assertCode("2503524008490007320");
        assertCode("2503538003200010251");
        assertCode("1234567890123456787");
        assertEan("0201088030402");
        if (!"0201088030402".equals(FormulaEngine.calculateT2("32", "0.95", "0201088").finalCode)) {
            throw new AssertionError("Unexpected T2 calculation");
        }
        assertT2Amount("1", "1", "00100");
        assertT2Amount("10", "1.2", "01200");
        assertT2Amount("1", "12.34", "01234");
        assertT2Amount("1", "1234", null);
        assertRejectedT2("1", "12.345");
        System.out.println("Code128 core tests passed");
    }

    private static void assertT2Amount(String quantity, String third, String expected) {
        try {
            FormulaEngine.T2Result result = FormulaEngine.calculateT2(quantity, third, "0201088");
            if (expected == null || !expected.equals(result.amountDigits)) {
                throw new AssertionError(quantity + " × " + third + " produced " + result.amountDigits);
            }
        } catch (IllegalArgumentException error) {
            if (expected != null) throw error;
        }
    }

    private static void assertRejectedT2(String quantity, String third) {
        try {
            FormulaEngine.calculateT2(quantity, third, "0201088");
            throw new AssertionError("Expected rejection for third field: " + third);
        } catch (IllegalArgumentException expected) {
            // Correct: the third field contains more than four digits.
        }
    }

    private static void assertCode(String payload) {
        Code128Codec.Encoded encoded = Code128Codec.encodeDigits(payload);
        String decoded = Code128Codec.decodeAndValidate(encoded.symbols);
        if (!payload.equals(decoded)) {
            throw new AssertionError(payload + " != " + decoded);
        }
    }

    private static void assertEan(String payload) {
        Ean13Codec.validate(payload);
        String bits = Ean13Codec.encode(payload);
        if (bits.length() != 95) throw new AssertionError("EAN-13 must contain 95 modules");
    }
}
