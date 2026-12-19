import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;

public class TransferTask implements Callable<Integer> {

    private final Bank bank;
    private final int[] accountIds;
    private final int operations;
    private final long maxAmount;

    public TransferTask(Bank bank, int[] accountIds,
                        int operations, long maxAmount) {
        if (accountIds.length < 2 || operations <= 0 || maxAmount <= 0) {
            throw new IllegalArgumentException(
                    "Неверные параметры нагрузки"
            );
        }

        Set<Integer> unique = new HashSet<>();

        for (int id : accountIds) {
            bank.getAccount(id);

            if (!unique.add(id)) {
                throw new IllegalArgumentException(
                        "Номера счетов не должны повторяться"
                );
            }
        }

        this.bank = bank;
        this.accountIds = accountIds.clone();
        this.operations = operations;
        this.maxAmount = maxAmount;
    }

    @Override
    public Integer call() throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        int successful = 0;

        for (int i = 0; i < operations; i++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Нагрузка остановлена");
            }

            int from = random.nextInt(accountIds.length);
            int to = random.nextInt(accountIds.length - 1);

            if (to >= from) {
                to++;
            }

            long amount = random.nextLong(maxAmount) + 1;

            if (bank.transfer(
                    accountIds[from],
                    accountIds[to],
                    amount
            )) {
                successful++;
            }
        }

        return successful;
    }
}