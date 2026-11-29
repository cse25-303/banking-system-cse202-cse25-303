package bank.dao;

import bank.*;

import java.math.BigDecimal;

/**
 * Inserts 10 sample customers (6 individuals, 4 businesses) with 16 accounts and their history.
 * Run this main class before the presentation. It is safe to run twice: existing usernames are skipped.
 * Every sample customer's password is: pass123
 */
public class SampleData {

    private static final UserDAO users = new UserDAO();
    private static final AccountDAO accounts = new AccountDAO();

    public static void main(String[] args) {
        Database.init();
        int created = seed();
        System.out.println(created + " sample customer(s) inserted. Password for all of them: pass123");
    }

    /** Used at start-up: fills an empty database with the sample customers so the system is never empty on a first run. */
    public static int seedIfEmpty() {
        return users.findAllCustomers().isEmpty() ? seed() : 0;
    }

    public static int seed() {
        int created = 0;

        Customer c = person("kabo", "Kabo", "Seretse", "Plot 101, Gaborone", "71110001", "100100101");
        if (c != null) {
            savings(c, "1500.00");
            Account cheque = cheque(c, "Debswana", "Orapa", "8000.00");
            cheque.withdraw(new BigDecimal("500.00"));
            accounts.update(cheque);
            created++;
        }
        c = person("naledi", "Naledi", "Kgosi", "Plot 22, Francistown", "71110002", "100100102");
        if (c != null) {
            savings(c, "800.00");
            Account inv = investment(c, "2500.00");
            inv.withdraw(new BigDecimal("300.00"));
            accounts.update(inv);
            created++;
        }
        c = person("tshepo", "Tshepo", "Modise", "Plot 7, Maun", "71110003", "100100103");
        if (c != null) {
            savings(c, "250.50");
            cheque(c, "Choppies", "Gaborone", "4200.00");
            created++;
        }
        c = person("lesedi", "Lesedi", "Mothibi", "Plot 55, Palapye", "", "100100104");
        if (c != null) {
            investment(c, "5000.00");
            savings(c, "100.00");
            created++;
        }
        c = person("mpho", "Mpho", "Dintwe", "Plot 9, Kasane", "71110005", "100100105");
        if (c != null) {
            savings(c, "3000.00");
            created++;
        }
        c = person("onalenna", "Onalenna", "Tau", "Plot 310, Gaborone", "71110006", "100100106");
        if (c != null) {
            Account cheque = cheque(c, "Mascom", "Gaborone", "6500.00");
            cheque.withdraw(new BigDecimal("1200.00"));
            cheque.deposit(new BigDecimal("300.00"));
            accounts.update(cheque);
            created++;
        }
        c = company("kgalagadi_traders", "Kgalagadi Traders", "BW00001001", "Industrial Site, Gaborone", "3900001");
        if (c != null) {
            savings(c, "20000.00");
            investment(c, "15000.00");
            created++;
        }
        c = company("delta_logistics", "Delta Logistics", "BW00001002", "Plot 8, Francistown", "2410002");
        if (c != null) {
            Account inv = investment(c, "50000.00");
            inv.withdraw(new BigDecimal("5000.00"));
            accounts.update(inv);
            created++;
        }
        c = company("okavango_tours", "Okavango Tours", "BW00001003", "Airport Road, Maun", "6860003");
        if (c != null) {
            savings(c, "7500.00");
            created++;
        }
        c = company("baobab_foods", "Baobab Foods", "BW00001004", "Plot 4, Lobatse", "5330004");
        if (c != null) {
            savings(c, "12000.00");
            investment(c, "1000.00");
            created++;
        }
        return created;
    }

    // ---------- helpers: each returns null if the username already exists ----------

    private static Customer person(String username, String first, String surname, String address, String phone, String id) {
        if (users.usernameExists(username)) return null;
        IndividualCustomer c = new IndividualCustomer(0, username, User.hashPassword("pass123"),
                address, phone, first, surname, id);
        users.save(c);
        return c;
    }

    private static Customer company(String username, String name, String regNo, String address, String phone) {
        if (users.usernameExists(username)) return null;
        BusinessCustomer c = new BusinessCustomer(0, username, User.hashPassword("pass123"),
                address, phone, name, regNo);
        users.save(c);
        return c;
    }

    private static Account savings(Customer c, String deposit) {
        Account a = new SavingsAccount(accounts.nextAccountNumber(AccountType.SAVINGS), "Gaborone Main", new BigDecimal(deposit));
        c.openAccount(a);
        accounts.save(a);
        return a;
    }

    /** Saved already; the caller may add more deposits/withdrawals and then call accounts.update(). */
    private static Account investment(Customer c, String deposit) {
        Account a = new InvestmentAccount(accounts.nextAccountNumber(AccountType.INVESTMENT), "Gaborone Main", new BigDecimal(deposit));
        c.openAccount(a);
        accounts.save(a);
        return a;
    }

    private static Account cheque(Customer c, String company, String companyAddress, String deposit) {
        Account a = new ChequeAccount(accounts.nextAccountNumber(AccountType.CHEQUE), "Gaborone Main",
                new BigDecimal(deposit), company, companyAddress);
        c.openAccount(a);
        accounts.save(a);
        return a;
    }
}
