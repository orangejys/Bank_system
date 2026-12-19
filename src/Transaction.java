import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class Transaction {

    public enum Type {
        TRANSFER("Перевод"),
        DEPOSIT("Пополнение"),
        WITHDRAWAL("Снятие");

        private final String title;

        Type(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    private final long number;
    private final LocalDateTime time;
    private final Type type;
    private final int fromId;
    private final int toId;
    private final long amount;

    public Transaction(long number, Type type,
                       int fromId, int toId, long amount) {
        this.number = number;
        this.time = LocalDateTime.now();
        this.type = type;
        this.fromId = fromId;
        this.toId = toId;
        this.amount = amount;
    }

    public long getNumber() {
        return number;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public Type getType() {
        return type;
    }

    public int getFromId() {
        return fromId;
    }

    public int getToId() {
        return toId;
    }

    public long getAmount() {
        return amount;
    }

    @Override
    public String toString() {
        String from = fromId == 0 ? "—" : Integer.toString(fromId);
        String to = toId == 0 ? "—" : Integer.toString(toId);

        return "#" + number + "  "
                + time.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                + "  " + type
                + ": " + from + " → " + to
                + ", " + Money.format(amount);
    }
}