package bank.controller;

import bank.Account;
import bank.Administrator;
import bank.dao.AccountDAO;

import java.util.List;

/** The administrator's monthly interest run. */
public class InterestController {

    private final Administrator admin;
    private final AccountDAO accountDAO = new AccountDAO();

    public InterestController(Administrator admin) {
        this.admin = admin;
    }

    /** Pays interest to every eligible account. Returns how many accounts were paid. All or nothing. */
    public int runMonthlyInterest() {
        List<Account> accounts = accountDAO.findAll();
        int paid = admin.payMonthlyInterest(accounts);
        accountDAO.updateAll(accounts);          // one all-or-nothing save for the whole run
        return paid;
    }
}
