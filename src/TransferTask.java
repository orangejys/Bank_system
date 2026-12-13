public class TransferTask implements Runnable {

    private final Bank bank;
    private final int fromId;
    private final int toId;
    private final long amount;
    private final int repetitions;

    public TransferTask(Bank bank, int fromId, int toId, long amount, int repetitions) {
        if (repetitions <= 0) {
            throw new IllegalArgumentException("Количество повторений должно быть положительным");
        }

        this.bank = bank;
        this.fromId = fromId;
        this.toId = toId;
        this.amount = amount;
        this.repetitions = repetitions;
    }

    @Override
    public void run() {
        int successful = 0;

        for (int i = 0; i < repetitions; i++) {
            if (bank.transfer(fromId, toId, amount)) {
                successful++;
            }
        }

        System.out.println(Thread.currentThread().getName() + ": успешных переводов — " + successful);
    }
}