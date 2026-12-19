import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Bank {

    private final Map<Integer, BankAccount> accounts = new HashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    private long nextTransactionNumber = 1;

    public synchronized void createAccount(int id, long balance) {
        if (accounts.containsKey(id)) {
            throw new IllegalArgumentException(
                    "Счёт №" + id + " уже существует"
            );
        }

        accounts.put(id, new BankAccount(id, balance));
    }

    public synchronized BankAccount getAccount(int id) {
        BankAccount account = accounts.get(id);

        if (account == null) {
            throw new IllegalArgumentException(
                    "Счёт №" + id + " не найден"
            );
        }

        return account;
    }

    public synchronized List<BankAccount> getAccounts() {
        List<BankAccount> result = new ArrayList<>(accounts.values());

        result.sort(Comparator.comparingInt(BankAccount::getId));

        return result;
    }

    // Вызываем до нагрузки и после завершения всех потоков.
    public long getTotalBalance() {
        long total = 0;

        for (BankAccount account : getAccounts()) {
            total = Math.addExact(total, account.getBalance());
        }

        return total;
    }


    //Возвращаю копию списка чтобы предотвратить очистку журнала извне, например bank.getTransactions().clear()
    public List<Transaction> getTransactions() {
        synchronized (transactions) {
            return new ArrayList<>(transactions);
        }
    }

    public void deposit(int id, long amount) {
        BankAccount account = getAccount(id);

        synchronized (account) {
            account.deposit(amount);

            addTransaction(
                    Transaction.Type.DEPOSIT, 0, id, amount
            );
        }
    }

    public boolean withdraw(int id, long amount) {
        BankAccount account = getAccount(id);

        synchronized (account) {
            if (!account.withdraw(amount)) {
                return false;
            }

            addTransaction(
                    Transaction.Type.WITHDRAWAL, id, 0, amount
            );

            return true;
        }
    }

    public boolean transfer(int fromId, int toId, long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Сумма перевода должна быть положительной"
            );
        }

        if (fromId == toId) {
            throw new IllegalArgumentException(
                    "Выберите два разных счёта"
            );
        }

        BankAccount from = getAccount(fromId);
        BankAccount to = getAccount(toId);

        BankAccount first = fromId < toId ? from : to;
        BankAccount second = fromId < toId ? to : from;

        //Блокировка ситуации когда один поток будет удерживать первый счёт, а второй поток -- второй счёт
        synchronized (first) {
            synchronized (second) {
                if (from.getBalance() < amount) {
                    return false;
                }

                // Переполнение проверяем до списания денег.
                Math.addExact(to.getBalance(), amount);

                from.withdraw(amount);
                to.deposit(amount);

                addTransaction(
                        Transaction.Type.TRANSFER,
                        fromId,
                        toId,
                        amount
                );

                return true;
            }
        }
    }

    private void addTransaction(Transaction.Type type,
                                int from, int to, long amount) {
        synchronized (transactions) {
            transactions.add(new Transaction(
                    nextTransactionNumber++,
                    type,
                    from,
                    to,
                    amount
            ));
        }
    }


    public synchronized List<Integer> createAccounts(int count, long balance) {
        if (count <= 0 || balance < 0) {
            throw new IllegalArgumentException(
                    "Количество должно быть положительным, баланс — неотрицательным"
            );
        }

        int maxId = 0;

        for (int id : accounts.keySet()) {
            maxId = Math.max(maxId, id);
        }

        if ((long) maxId + count > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Недостаточно доступных номеров счетов"
            );
        }


        long addedMoney = Math.multiplyExact(balance, (long) count);
        Math.addExact(getTotalBalance(), addedMoney);

        List<Integer> created = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            int id = maxId + i + 1;

            accounts.put(id, new BankAccount(id, balance));
            created.add(id);
        }

        return created;
    }



}