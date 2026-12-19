public class BankAccount {

    private final int id;
    private long balance;


    public BankAccount(int id, long balance) {
        if (id <= 0 || balance < 0) {
            throw new IllegalArgumentException("неверные данные аккаунта, так как номер счёта должен быть положительным, баланс неотрицательным");
        }


        this.id = id;
        this.balance = balance;
    }

    public int getId() {
        return id;
    }


    public synchronized long getBalance() {
        return balance;
    }

    public synchronized boolean withdraw( long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительной");
        }

        if (balance < amount) {
            return false;
        }

        balance -= amount;
        return true;
    }

    public synchronized void deposit (long amount){
        if (amount <= 0) {
            throw new IllegalArgumentException("Сумма должна быть положительной");
        }


        balance = Math.addExact(balance, amount);

    }











}