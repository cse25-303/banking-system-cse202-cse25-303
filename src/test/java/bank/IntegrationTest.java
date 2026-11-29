package bank;

import bank.controller.*;
import bank.dao.*;

import java.math.BigDecimal;
import java.util.List;

/**
 * Integration test: controller -> core model -> JDBC -> database, using a throw-away in-memory database.
 * Run it: every line should say PASS. (The GUI only calls these same controller methods.)
 */
public class IntegrationTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        Database.useUrl("jdbc:h2:mem:itest;DB_CLOSE_DELAY=-1");
        Database.init();

        LoginController login = new LoginController();
        CustomerController customers = new CustomerController();

        System.out.println("== Registration and login ==");
        customers.registerIndividual("thabo", "secret1", "Thabo", "Molefe", "Gaborone", "123456789", "");
        check("T01 Individual registers (phone optional) and can log in",
                login.login("thabo", "secret1") instanceof IndividualCustomer);
        check("T02 Duplicate username is rejected", fails(() ->
                customers.registerIndividual("thabo", "x", "A", "B", "C", "1", "")));
        check("T03 Missing required field is rejected", fails(() ->
                customers.registerIndividual("newuser", "x", "", "B", "C", "1", "")));
        check("T04 Wrong password is rejected", fails(() -> login.login("thabo", "wrong")));
        check("T05 Empty username/password is rejected", fails(() -> login.login("", "")));
        check("T06 Unknown user is rejected", fails(() -> login.login("nobody", "x")));

        System.out.println("== Customer accounts and transactions ==");
        Customer thabo = (Customer) login.login("thabo", "secret1");
        AccountController acc = new AccountController(thabo);

        Account sav = acc.openAccount(AccountType.SAVINGS, "1000.00", null, null);
        Account inv = acc.openAccount(AccountType.INVESTMENT, "1000.00", null, null);
        check("T07 Customer holds multiple accounts (saved in the database)", acc.getAccounts().size() == 2);
        check("T08 Savings needs a deposit above 0", fails(() -> acc.openAccount(AccountType.SAVINGS, "0", null, null)));
        check("T09 Investment needs at least BWP 500", fails(() -> acc.openAccount(AccountType.INVESTMENT, "499.99", null, null)));
        check("T10 Cheque needs company name and address", fails(() -> acc.openAccount(AccountType.CHEQUE, "100", "", "")));
        acc.openAccount(AccountType.CHEQUE, "100.00", "Debswana", "Orapa");
        check("T11 Cheque account opens with employer details", acc.getAccounts().size() == 3);

        check("T12 Deposit updates balance in the database",
                acc.deposit(sav.getAccountNumber(), "250.00").compareTo(new BigDecimal("1250.00")) == 0);
        check("T13 Savings withdrawal is refused", fails(() -> acc.withdraw(sav.getAccountNumber(), "10")));
        check("T14 Investment withdrawal works",
                acc.withdraw(inv.getAccountNumber(), "300.00").compareTo(new BigDecimal("700.00")) == 0);
        check("T15 Cannot withdraw more than the balance", fails(() -> acc.withdraw(inv.getAccountNumber(), "5000")));
        check("T16 Negative / text / 3-decimal amounts are rejected",
                fails(() -> acc.deposit(sav.getAccountNumber(), "-5"))
                        && fails(() -> acc.deposit(sav.getAccountNumber(), "abc"))
                        && fails(() -> acc.deposit(sav.getAccountNumber(), "1.234")));

        List<Transaction> history = acc.getHistory(sav.getAccountNumber());
        check("T17 History was saved (opening deposit + deposit)", history.size() == 2
                && history.get(1).getBalanceAfter().compareTo(new BigDecimal("1250.00")) == 0);

        System.out.println("== Business rules ==");
        customers.registerBusiness("acme", "bizpass", "Acme Ltd", "BW123", "Plot 1", "3900000");
        Customer acme = (Customer) login.login("acme", "bizpass");
        AccountController bizAcc = new AccountController(acme);
        check("T18 Business cannot open a Cheque account", fails(() ->
                bizAcc.openAccount(AccountType.CHEQUE, "100", "Acme", "Plot 1")));
        bizAcc.openAccount(AccountType.SAVINGS, "500.00", null, null);
        check("T19 Business can open Savings", bizAcc.getAccounts().size() == 1);
        check("T20 A customer cannot touch another customer's account", fails(() ->
                bizAcc.deposit(sav.getAccountNumber(), "10")));

        System.out.println("== Customer self-service ==");
        customers.updateDetails(thabo, "New Address 5", "71234567");
        Customer reloaded = (Customer) login.login("thabo", "secret1");
        check("T21 Updated address and phone are saved", reloaded.getAddress().equals("New Address 5")
                && reloaded.getPhone().equals("71234567"));
        check("T22 Change password: wrong old password is refused", !login.changePassword("nope", "newpass"));
        check("T23 Change password works and is saved", login.changePassword("secret1", "newpass")
                && login.login("thabo", "newpass") != null);
        check("T24 Old password no longer works", fails(() -> login.login("thabo", "secret1")));
        check("T25 Password is stored as a hash, not plain text",
                !reloaded.getPasswordHash().equals("secret1") && reloaded.getPasswordHash().length() == 64);

        System.out.println("== Administrator ==");
        Administrator admin = (Administrator) login.login("admin", "admin123");
        check("T26 Default administrator can log in", admin != null);
        InterestController interest = new InterestController(admin);
        int paid = interest.runMonthlyInterest();
        check("T27 Interest run pays Savings and Investment accounts (3 of them)", paid == 3);
        Account savAfter = new AccountDAO().findByNumber(sav.getAccountNumber());
        Account invAfter = new AccountDAO().findByNumber(inv.getAccountNumber());
        check("T28 Savings got 0.05% (1250.00 -> 1250.63)", savAfter.getBalance().compareTo(new BigDecimal("1250.63")) == 0);
        check("T29 Investment got 5% (700.00 -> 735.00)", invAfter.getBalance().compareTo(new BigDecimal("735.00")) == 0);
        check("T30 Interest is recorded as an INTEREST transaction in the database",
                savAfter.getTransactions().get(savAfter.getTransactions().size() - 1).getType() == TransactionType.INTEREST);
        check("T31 A second run in the same month pays nobody", interest.runMonthlyInterest() == 0);
        check("T32 Admin sees all customers with accounts", customers.getAllCustomers().size() == 2);
        check("T33 Admin can search by name / account number",
                customers.search("molefe").size() == 1 && customers.search(sav.getAccountNumber()).size() == 1
                        && customers.search("zzz").isEmpty());
        customers.resetPassword(admin, reloaded.getUserId(), "reset99");
        check("T34 Admin resets a customer's password", login.login("thabo", "reset99") != null);

        System.out.println("== All-or-nothing saving ==");
        Account broken = new SavingsAccount("SAV-BROKEN", "Main", new BigDecimal("10.00"), java.time.LocalDate.now(), 99999, null);
        broken.deposit(new BigDecimal("5.00"));
        check("T35 Saving an account for a non-existent customer fails", fails(() -> new AccountDAO().save(broken)));
        check("T36 ...and leaves nothing behind (no account, no history)",
                new AccountDAO().findByNumber("SAV-BROKEN") == null
                        && new TransactionDAO().findByAccount("SAV-BROKEN").isEmpty());

        System.out.println("== Sample data ==");
        int created = SampleData.seed();
        check("T37 Sample data inserts 10 customers", created == 10);
        check("T38 Running it again inserts none", SampleData.seed() == 0);

        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }

    /** true if the action throws any exception */
    private static boolean fails(Runnable action) {
        try {
            action.run();
            return false;
        } catch (Exception e) {
            return true;
        }
    }
}
