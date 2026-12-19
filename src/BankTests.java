import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

public class BankTests {

    public static void main(String[] args) throws Exception {
        testMoney();
        testCreation();
        testOperations();
        testCompetingTransfers();
        testRandomTransfers();

        System.out.println("Все тесты пройдены");
    }

    private static void testMoney() {
        check(
                Money.parse("1500,50") == 150050,
                "Перевод рублей в копейки"
        );

        check(
                Money.parse("0.01") == 1,
                "Одна копейка"
        );

        expectError(() -> Money.parse("1,001"));
        expectError(() -> Money.parse("abc"));

        System.out.println("OK: денежные суммы");
    }

    private static void testCreation() {
        Bank bank = new Bank();

        check(
                bank.getAccounts().isEmpty(),
                "Новый банк должен быть пустым"
        );

        check(
                bank.getTransactions().isEmpty(),
                "Начальный журнал должен быть пустым"
        );

        List<Integer> ids = bank.createAccounts(
                3, Money.parse("1000")
        );

        check(
                ids.equals(Arrays.asList(1, 2, 3)),
                "Автоматические номера"
        );

        for (int id : ids) {
            check(
                    bank.getAccount(id).getBalance()
                            == Money.parse("1000"),
                    "Начальный баланс"
            );
        }

        bank.createAccount(10, 0);

        check(
                bank.createAccounts(2, 0)
                        .equals(Arrays.asList(11, 12)),
                "Новые номера не пересекаются со старыми"
        );

        expectError(() -> bank.createAccounts(0, 100));
        expectError(() -> bank.createAccounts(2, -1));
        expectError(() -> bank.createAccounts(2, Long.MAX_VALUE));

        check(
                bank.getAccounts().size() == 6,
                "Ошибка не должна создавать часть счетов"
        );

        check(
                bank.getTotalBalance() == Money.parse("3000"),
                "Общий начальный баланс"
        );

        System.out.println("OK: создание счетов и ошибочные параметры");
    }

    private static void testOperations() {
        Bank bank = new Bank();
        bank.createAccounts(2, Money.parse("1000"));

        bank.deposit(1, Money.parse("100"));

        check(
                bank.withdraw(1, Money.parse("50")),
                "Снятие денег"
        );

        check(
                bank.transfer(1, 2, Money.parse("200")),
                "Перевод денег"
        );

        check(
                bank.getAccount(1).getBalance()
                        == Money.parse("850"),
                "Баланс отправителя"
        );

        check(
                bank.getAccount(2).getBalance()
                        == Money.parse("1200"),
                "Баланс получателя"
        );

        check(
                bank.getTotalBalance() == Money.parse("2050"),
                "Сумма после пополнения и снятия"
        );

        check(
                !bank.withdraw(1, Money.parse("2000")),
                "Недостаток денег при снятии"
        );

        check(
                !bank.transfer(1, 2, Money.parse("2000")),
                "Недостаток денег при переводе"
        );

        expectError(() -> bank.deposit(1, 0));
        expectError(() -> bank.withdraw(1, -1));
        expectError(() -> bank.transfer(1, 1, 1));
        expectError(() -> bank.transfer(1, 999, 1));
        expectError(() -> bank.createAccount(1, 100));

        check(
                bank.getTransactions().size() == 3,
                "Журнал только успешных операций"
        );

        check(
                bank.getAccount(1).getBalance()
                        == Money.parse("850"),
                "Отказы не меняют баланс"
        );

        Bank overflow = new Bank();
        overflow.createAccount(1, 100);
        overflow.createAccount(2, Long.MAX_VALUE);

        expectError(() -> overflow.transfer(1, 2, 1));

        check(
                overflow.getAccount(1).getBalance() == 100,
                "При переполнении деньги не списываются"
        );

        check(
                overflow.getAccount(2).getBalance() == Long.MAX_VALUE,
                "При переполнении нет зачисления"
        );

        check(
                overflow.getTransactions().isEmpty(),
                "Переполнение не попадает в журнал успехов"
        );

        System.out.println("OK: операции, отказы и переполнение");
    }

    private static void testCompetingTransfers() throws Exception {
        Bank bank = new Bank();

        bank.createAccount(1, Money.parse("100"));
        bank.createAccount(2, 0);
        bank.createAccount(3, 0);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() -> {
                start.await();

                return bank.transfer(
                        1, 2, Money.parse("80")
                );
            });

            Future<Boolean> second = executor.submit(() -> {
                start.await();

                return bank.transfer(
                        1, 3, Money.parse("80")
                );
            });

            start.countDown();

            boolean a = first.get(5, TimeUnit.SECONDS);
            boolean b = second.get(5, TimeUnit.SECONDS);

            check(
                    a != b,
                    "Должен пройти ровно один перевод"
            );

            check(
                    bank.getAccount(1).getBalance()
                            == Money.parse("20"),
                    "Остаток после конкурирующих переводов"
            );

            check(
                    bank.getTotalBalance() == Money.parse("100"),
                    "Общая сумма сохранена"
            );

            check(
                    bank.getTransactions().size() == 1,
                    "Одна запись об успешном переводе"
            );

        } finally {
            executor.shutdownNow();
        }

        System.out.println(
                "OK: два потока конкурируют за один остаток"
        );
    }

    private static void testRandomTransfers() throws Exception {
        Bank bank = new Bank();

        // Хватит, даже если один счёт отправит все 40000 переводов.
        long initialBalance = Money.parse("4000000");

        bank.createAccounts(6, initialBalance);

        int[] ids = bank.getAccounts().stream()
                .mapToInt(BankAccount::getId)
                .toArray();

        long before = bank.getTotalBalance();

        List<TransferTask> tasks = new ArrayList<>();

        for (int i = 0; i < 8; i++) {
            tasks.add(new TransferTask(
                    bank, ids, 5000, Money.parse("100")
            ));
        }

        int successful = 0;
        ExecutorService executor = Executors.newFixedThreadPool(8);

        try {
            List<Future<Integer>> futures = executor.invokeAll(
                    tasks, 10, TimeUnit.SECONDS
            );

            for (Future<Integer> future : futures) {
                successful += future.get();
            }

        } finally {
            executor.shutdownNow();
        }

        List<Transaction> history = bank.getTransactions();

        check(
                successful == 40000,
                "Все 40000 переводов должны пройти"
        );

        check(
                bank.getTotalBalance() == before,
                "Сумма после 40000 попыток"
        );

        check(
                history.size() == successful,
                "Число записей журнала"
        );

        // Восстанавливаем остатки, используя только журнал.
        Map<Integer, Long> replay = new HashMap<>();

        for (int id : ids) {
            replay.put(id, initialBalance);
        }

        for (Transaction transaction : history) {
            int from = transaction.getFromId();
            int to = transaction.getToId();

            check(
                    from != to,
                    "Отправитель отличается от получателя"
            );

            check(
                    transaction.getAmount() > 0
                            && transaction.getAmount()
                            <= Money.parse("100"),
                    "Сумма в заданном диапазоне"
            );

            replay.put(
                    from,
                    replay.get(from) - transaction.getAmount()
            );

            replay.put(
                    to,
                    replay.get(to) + transaction.getAmount()
            );

            check(
                    replay.get(from) >= 0,
                    "По журналу не должно быть перерасхода"
            );
        }

        for (int id : ids) {
            long actual = bank.getAccount(id).getBalance();

            check(actual >= 0, "Нет отрицательного баланса");

            check(
                    actual == replay.get(id),
                    "Баланс совпадает с восстановленным по журналу"
            );
        }

        System.out.println(
                "OK: 40000 случайных попыток "
                        + "и восстановление балансов по журналу"
        );
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectError(Runnable action) {
        try {
            action.run();

        } catch (IllegalArgumentException | ArithmeticException expected) {
            return;
        }

        throw new AssertionError(
                "Ожидалась ошибка, но операция прошла"
        );
    }
}