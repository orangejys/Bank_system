import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class Main {

    private static final Bank bank = new Bank();
    private static final Scanner input = new Scanner(System.in);


    private static void createManyAccounts() {
        int count = readInt("Количество счетов: ");

        long balance = readMoney(
                "Начальный баланс каждого счёта, руб.: "
        );

        List<Integer> ids = bank.createAccounts(count, balance);

        System.out.println("Создано счетов: " + ids.size());

        System.out.println(
                "Номера: " + ids.get(0)
                        + "–" + ids.get(ids.size() - 1)
        );

        System.out.println(
                "Баланс каждого: " + Money.format(balance)
        );
    }

    public static void main(String[] args) {
        try {
            runMenu();
        } finally {
            input.close();
        }
    }

    private static void runMenu() {
        while (true) {
            System.out.println("\nБАНКОВСКАЯ СИСТЕМА");
            System.out.println("1. Создать счёт");
            System.out.println("2. Показать счета");
            System.out.println("3. Пополнить счёт");
            System.out.println("4. Снять деньги");
            System.out.println("5. Перевести деньги");
            System.out.println("6. Журнал операций");
            System.out.println("7. Случайные переводы в нескольких потоках");
            System.out.println("8. Создать несколько счетов");
            System.out.println("0. Выход");

            try {
                switch (readInt("Выберите пункт: ")) {
                    case 1:
                        createAccount();
                        break;

                    case 2:
                        showAccounts();
                        break;

                    case 3:
                        deposit();
                        break;

                    case 4:
                        withdraw();
                        break;

                    case 5:
                        transfer();
                        break;

                    case 6:
                        showHistory();
                        break;

                    case 7:
                        runRandomTransfers();
                        break;

                    case 8:
                        createManyAccounts();
                        break;

                    case 0:
                        return;

                    default:
                        System.out.println("Такого пункта нет");
                }

            } catch (IllegalArgumentException exception) {
                System.out.println("Ошибка: " + exception.getMessage());

            } catch (ArithmeticException exception) {
                System.out.println(
                        "Ошибка: сумма превышает допустимый диапазон"
                );

            } catch (ExecutionException exception) {
                System.out.println(
                        "Ошибка задачи: " + exception.getCause().getMessage()
                );

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                System.out.println("Работа прервана");
                return;

            } catch (NoSuchElementException exception) {
                System.out.println("\nВвод завершён");
                return;
            }
        }
    }

    private static void createAccount() {
        int id = readInt("Номер нового счёта: ");
        long balance = readMoney("Начальный баланс, руб.: ");

        Math.addExact(bank.getTotalBalance(), balance);
        bank.createAccount(id, balance);

        System.out.println("Счёт открыт");
    }

    private static void showAccounts() {
        for (BankAccount account : bank.getAccounts()) {
            System.out.println(
                    "Счёт №" + account.getId() + ": "
                            + Money.format(account.getBalance())
            );
        }

        System.out.println(
                "Всего в банке: " + Money.format(bank.getTotalBalance())
        );
    }

    private static void deposit() {
        int id = readInt("Номер счёта: ");
        long amount = readMoney("Сумма пополнения, руб.: ");

        Math.addExact(bank.getTotalBalance(), amount);
        bank.deposit(id, amount);

        System.out.println("Счёт пополнен");
    }

    private static void withdraw() {
        int id = readInt("Номер счёта: ");
        long amount = readMoney("Сумма снятия, руб.: ");

        System.out.println(
                bank.withdraw(id, amount)
                        ? "Деньги сняты"
                        : "Недостаточно средств"
        );
    }

    private static void transfer() {
        int from = readInt("Счёт отправителя: ");
        int to = readInt("Счёт получателя: ");
        long amount = readMoney("Сумма перевода, руб.: ");

        System.out.println(
                bank.transfer(from, to, amount)
                        ? "Перевод выполнен"
                        : "Недостаточно средств"
        );
    }

    private static void showHistory() {
        int id = readInt("Номер счёта или 0 для всех: ");

        if (id != 0) {
            bank.getAccount(id);
        }

        int limit = readInt(
                "Сколько последних записей показать? 0 — все: "
        );

        if (limit < 0) {
            throw new IllegalArgumentException(
                    "Количество не может быть отрицательным"
            );
        }

        List<Transaction> history = bank.getTransactions().stream()
                .filter(t -> id == 0
                        || t.getFromId() == id
                        || t.getToId() == id)
                .collect(Collectors.toList());

        long skip = limit == 0
                ? 0
                : Math.max(0, history.size() - limit);

        history.stream()
                .skip(skip)
                .forEach(System.out::println);

        System.out.println(
                "Показано " + (history.size() - skip)
                        + " из " + history.size() + " записей"
        );
    }

    private static void runRandomTransfers()
            throws InterruptedException, ExecutionException {

        int threads = readInt("Количество потоков (1–16): ");
        int operations = readInt("Попыток на один поток: ");
        long maxAmount = readMoney("Максимум перевода, руб.: ");

        if (threads < 1 || threads > 16
                || operations <= 0
                || (long) threads * operations > 100000
                || maxAmount <= 0) {
            throw new IllegalArgumentException(
                    "Нужны 1–16 потоков, положительные суммы "
                            + "и не больше 100000 попыток"
            );
        }

        int[] ids = bank.getAccounts().stream()
                .mapToInt(BankAccount::getId)
                .toArray();

        if (ids.length < 2) {
            throw new IllegalArgumentException(
                    "Нужно хотя бы два счёта"
            );
        }

        List<TransferTask> tasks = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            tasks.add(new TransferTask(
                    bank, ids, operations, maxAmount
            ));
        }

        long before = bank.getTotalBalance();
        int journalBefore = bank.getTransactions().size();

        long start = System.nanoTime();
        int successful = 0;

        ExecutorService executor = Executors.newFixedThreadPool(threads);

        try {
            List<Future<Integer>> futures = executor.invokeAll(tasks);

            for (Future<Integer> future : futures) {
                successful += future.get();
            }

        } finally {
            executor.shutdownNow();
        }

        long elapsedMs = (System.nanoTime() - start) / 1000000;
        long after = bank.getTotalBalance();

        for (BankAccount account : bank.getAccounts()) {
            if (account.getBalance() < 0) {
                throw new IllegalStateException(
                        "Обнаружен отрицательный баланс"
                );
            }
        }

        if (before != after
                || bank.getTransactions().size() - journalBefore
                != successful) {
            throw new IllegalStateException(
                    "Нарушена целостность балансов или журнала"
            );
        }

        int attempted = threads * operations;

        System.out.println("Попыток: " + attempted);
        System.out.println("Успешных переводов: " + successful);
        System.out.println("Отказов: " + (attempted - successful));
        System.out.println("Сумма до: " + Money.format(before));
        System.out.println("Сумма после: " + Money.format(after));
        System.out.println("Время: " + elapsedMs + " мс");
        System.out.println("Баланс и журнал проверены");
    }

    private static int readInt(String prompt) {
        System.out.print(prompt);

        try {
            return Integer.parseInt(input.nextLine().trim());

        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Введите целое число"
            );
        }
    }

    private static long readMoney(String prompt) {
        System.out.print(prompt);
        return Money.parse(input.nextLine());
    }
}