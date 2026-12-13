import java.util.HashMap;
import java.util.Map;



public class Bank {
    private final Map<Integer, BankAccount> accounts = new HashMap<>();

    public synchronized void createAccount(int id, long balance) {
        if (accounts.containsKey(id)) {
            throw new IllegalArgumentException("Счёт уже существует");
        }

        accounts.put(id, new BankAccount(id, balance));
    }



    public synchronized BankAccount getAccount(int id) {
        BankAccount account = accounts.get(id);

        if (account == null ){
            throw new IllegalArgumentException("Счёт не найден: " + id);
        }

        return account;

    }

    public boolean transfer(int fromId, int toId, long amount){
        if (amount <= 0 ){
            throw new IllegalArgumentException("Сумма должна быть положительной");
        }

        if (fromId == toId){
            throw new IllegalArgumentException("Для перевода нужны разные счета");
        }


        BankAccount from = getAccount(fromId);
        BankAccount to = getAccount(toId);

        BankAccount first;
        BankAccount second;


        if (fromId < toId){
            first = from;
            second = to;
        } else{
            first = to;
            second = from;
        }
        //Блокировка ситуации когда один поток будет удерживать первый счёт, а второй поток -- второй счёт
        synchronized (first){
            synchronized (second){
                if (from.getBalance() < amount){
                    return false;
                }

                Math.addExact(to.getBalance(), amount);

                from.withdraw(amount);
                to.deposit(amount);

                return true;
            }
        }
    }
}
