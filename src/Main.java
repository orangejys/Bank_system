import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;




public class Main {
    public static void main(String[] args) throws InterruptedException, ExecutionException{

        Bank bank = new Bank();

        bank.createAccount(1, 100000);
        bank.createAccount(2, 50000);


        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> first = executor.submit(new TransferTask(bank, 1 , 2, 1, 10000));

            Future<?> second = executor.submit(new TransferTask(bank, 2, 1, 1, 10000));

            first.get();
            second.get();
        } finally {
            executor.shutdown();
        }

        long firstBalance = bank.getAccount(1).getBalance();
        long secondBalance = bank.getAccount(1).getBalance();

        System.out.println("Счёт 1: " + firstBalance);
        System.out.println("Счёт 2: " + secondBalance);
        System.out.println("Общая сумма: " + Math.addExact(firstBalance, secondBalance));







    }
}