package mx.jorge.codt1;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/** Fórmulas autónomas de T1 y T2; no requieren Excel. */
public final class FormulaEngine {
    private FormulaEngine() {}

    public static String calculateT1(String code, String price, String weight) {
        validateDigits(code, 7, "Código");
        validateDigits(price, 6, "Precio");
        validateDigits(weight, 5, "Peso");
        String base = code + price + weight;
        int total = 0;
        for (int i = 0; i < base.length(); i++) {
            int digit = base.charAt(i) - '0';
            total += (i % 2 == 0) ? digit * 3 : digit;
        }
        return base + ((10 - total % 10) % 10);
    }

    public static T2Result calculateT2(String quantity, String unitPrice, String productCode) {
        validateDigits(productCode, 7, "Primer campo");
        BigDecimal quantityNumber = parsePositiveNumber(quantity, "Segundo campo");
        validateDecimalDigitCount(unitPrice, 1, 4, "Tercer campo");
        BigDecimal priceNumber = parsePositiveNumber(unitPrice, "Tercer campo");
        BigDecimal product = quantityNumber.multiply(priceNumber).setScale(2, RoundingMode.HALF_UP);
        int cents;
        try {
            cents = product.movePointRight(2).intValueExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("El resultado no cabe en cinco cifras.");
        }
        if (cents < 0 || cents > 99999) {
            throw new IllegalArgumentException("El resultado debe estar entre 00000 y 99999.");
        }
        String amountDigits = String.format(Locale.US, "%05d", cents);
        String base = productCode + amountDigits;
        return new T2Result(product, amountDigits, Ean13Codec.appendCheckDigit(base));
    }

    private static BigDecimal parsePositiveNumber(String value, String label) {
        if (value == null || !value.matches("[0-9]+(?:[.,][0-9]+)?")) {
            throw new IllegalArgumentException(label + " debe ser un número válido.");
        }
        try {
            BigDecimal number = new BigDecimal(value.replace(',', '.'));
            if (number.signum() < 0) throw new NumberFormatException();
            return number;
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(label + " debe ser un número válido.");
        }
    }

    private static void validateDigits(String value, int length, String label) {
        if (value == null || !value.matches("[0-9]{" + length + "}")) {
            throw new IllegalArgumentException(label + " debe contener exactamente " + length + " dígitos.");
        }
    }

    private static void validateDecimalDigitCount(String value, int minimum, int maximum, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + " debe contener de " + minimum + " a " + maximum
                    + " dígitos sin contar el punto decimal.");
        }
        String digits = value.replace(".", "").replace(",", "");
        if (digits.length() < minimum || digits.length() > maximum || !digits.matches("[0-9]+")) {
            throw new IllegalArgumentException(label + " debe contener de " + minimum + " a " + maximum
                    + " dígitos sin contar el punto decimal.");
        }
    }

    public static final class T2Result {
        public final BigDecimal product;
        public final String amountDigits;
        public final String finalCode;

        T2Result(BigDecimal product, String amountDigits, String finalCode) {
            this.product = product;
            this.amountDigits = amountDigits;
            this.finalCode = finalCode;
        }
    }
}
