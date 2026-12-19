import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class Money {

    private Money() {
    }

    public static long parse(String rubles) {
        String text = rubles.trim()
                .replace(" ", "")
                .replace("\u00a0", "")
                .replace("\u202f", "")
                .replace(',', '.');

        try {
            if (!text.matches("[+-]?\\d+(\\.\\d{1,2})?")) {
                throw new NumberFormatException();
            }

            return new BigDecimal(text)
                    .movePointRight(2)
                    .longValueExact();

        } catch (NumberFormatException | ArithmeticException exception) {
            throw new IllegalArgumentException(
                    "Введите сумму в рублях, например 1500 или 1500,50"
            );
        }
    }

    public static String format(long kopecks) {
        NumberFormat format = NumberFormat.getNumberInstance(
                Locale.forLanguageTag("ru-RU")
        );

        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);

        return format.format(BigDecimal.valueOf(kopecks, 2)) + " ₽";
    }
}