package bank.controller;

import bank.*;
import bank.dao.AccountDAO;

import java.math.BigDecimal;
import java.util.List;

/** Everything a logged-in customer does with their accounts. */
public class AccountController {

    private static final String BRANCH = "Gaborone Main";

    private final Customer loggedInCustomer;
    private final AccountDAO accountDAO = new AccountDAO();

    public AccountController(Customer loggedInCustomer) {
        this.loggedInCustomer = loggedInCustomer;
    }

    public List<Account> getAccounts() {
        return accountDAO.findByCustomer(loggedInCustomer.getUserId());
    }

    /** The history of one of this customer's accounts, oldest first. */
    public List<Transaction> getHistory(String accountNumber) {
        return ownAccount(accountNumber).getTransactions();
    }

    /** The company details are only used (and required) for a Cheque account. */
    public Account openAccount(AccountType type, String depositText, String companyName, String companyAddress) {
        if (type == null) {
            throw new IllegalArgumentException("Choose an account type");
        }
        if (!loggedInCustomer.canOpen(type)) {
            throw new IllegalStateException("Business customers cannot open a Cheque account");
        }
        BigDecimal deposit = (depositText == null || depositText.trim().isEmpty()) ? null : parseAmount(depositText);
        String number = accountDAO.nextAccountNumber(type);

        Account account;
        switch (type) {
            case SAVINGS:    account = new SavingsAccount(number, BRANCH, deposit); break;
            case INVESTMENT: account = new InvestmentAccount(number, BRANCH, deposit); break;
            default:         account = new ChequeAccount(number, BRANCH, deposit, companyName, companyAddress); break;
        }
        loggedInCustomer.openAccount(account);     // sets the owner and applies the customer's rules
        accountDAO.save(account);                  // account + opening deposit saved together
        return account;
    }

    /** Returns the new balance. */
    public BigDecimal deposit(String accountNumber, String amountText) {
        Account account = ownAccount(accountNumber);
        account.deposit(parseAmount(amountText));
        accountDAO.update(account);                // balance + new history line saved together
        return account.getBalance();
    }

    /** Returns the new balance. Savings accounts refuse; nobody can go below zero. */
    public BigDecimal withdraw(String accountNumber, String amountText) {
        Account account = ownAccount(accountNumber);
        account.withdraw(parseAmount(amountText));
        accountDAO.update(account);
        return account.getBalance();
    }

    // ---------- helpers ----------

    private Account ownAccount(String accountNumber) {
        if (accountNumber == null) {
            throw new IllegalStateException("Select an account first");
        }
        Account account = accountDAO.findByNumber(accountNumber);
        if (account == null || account.getCustomerId() != loggedInCustomer.getUserId()) {
            throw new IllegalStateException("Account not found");
        }
        return account;
    }

    private BigDecimal parseAmount(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter an amount");
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("The amount must be a number, for example 250.00");
        }
    }
}
