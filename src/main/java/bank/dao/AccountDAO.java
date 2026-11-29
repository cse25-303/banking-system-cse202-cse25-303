package bank.dao;

import bank.*;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * All JDBC code for accounts. Every save/update is ONE all-or-nothing database transaction:
 * the account row and its new history lines are saved together, or not at all.
 */
public class AccountDAO {

    private final TransactionDAO transactionDAO = new TransactionDAO();

    /** CREATE: the account plus any history it already has (e.g. the opening deposit). */
    public void save(Account a) {
        String sql = "INSERT INTO accounts (account_number, customer_id, account_type, branch, balance, open_date, "
                + "last_interest_month, company_name, company_address) VALUES (?,?,?,?,?,?,?,?,?)";
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, a.getAccountNumber());
                    ps.setInt(2, a.getCustomerId());
                    ps.setString(3, a.getClass().getSimpleName());
                    ps.setString(4, a.getBranch());
                    ps.setBigDecimal(5, a.getBalance());
                    ps.setDate(6, Date.valueOf(a.getOpenDate()));
                    ps.setString(7, lastInterestOf(a));
                    if (a instanceof ChequeAccount) {
                        ps.setString(8, ((ChequeAccount) a).getCompanyName());
                        ps.setString(9, ((ChequeAccount) a).getCompanyAddress());
                    } else {
                        ps.setNull(8, Types.VARCHAR);
                        ps.setNull(9, Types.VARCHAR);
                    }
                    ps.executeUpdate();
                }
                saveNewTransactions(con, a);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not save account: " + e.getMessage(), e);
        }
    }

    /** A new, unused account number such as SAV1234567 / INV... / CHQ... */
    public String nextAccountNumber(AccountType type) {
        String prefix = type == AccountType.SAVINGS ? "SAV" : type == AccountType.INVESTMENT ? "INV" : "CHQ";
        String number;
        do {
            number = prefix + (1000000 + (int) (Math.random() * 9000000));
        } while (findByNumber(number) != null);
        return number;
    }

    /** READ one */
    public Account findByNumber(String accountNumber) {
        List<Account> list = query("SELECT * FROM accounts WHERE account_number = ?", accountNumber);
        return list.isEmpty() ? null : list.get(0);
    }

    /** READ all accounts of one customer */
    public List<Account> findByCustomer(int customerId) {
        return query("SELECT * FROM accounts WHERE customer_id = ? ORDER BY open_date, account_number", customerId);
    }

    /** READ every account (used by the monthly interest run) */
    public List<Account> findAll() {
        return query("SELECT * FROM accounts ORDER BY account_number", null);
    }

    /** UPDATE one account: its balance AND any history lines not yet saved, all or nothing. */
    public void update(Account a) {
        List<Account> one = new ArrayList<>();
        one.add(a);
        updateAll(one);
    }

    /** UPDATE many accounts as one all-or-nothing step (if one fails, none are changed). */
    public void updateAll(List<Account> accounts) {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                for (Account a : accounts) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE accounts SET balance = ?, last_interest_month = ? WHERE account_number = ?")) {
                        ps.setBigDecimal(1, a.getBalance());
                        ps.setString(2, lastInterestOf(a));
                        ps.setString(3, a.getAccountNumber());
                        ps.executeUpdate();
                    }
                    saveNewTransactions(con, a);
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not update account(s): " + e.getMessage(), e);
        }
    }

    /** DELETE (its history goes with it) */
    public void delete(String accountNumber) {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM accounts WHERE account_number = ?")) {
            ps.setString(1, accountNumber);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete account: " + e.getMessage(), e);
        }
    }

    // ---------- helpers ----------

    /** A history line with id 0 has never been saved. */
    private void saveNewTransactions(Connection con, Account a) throws SQLException {
        for (Transaction t : a.getTransactions()) {
            if (t.getTransactionId() == 0) {
                transactionDAO.insert(con, t);
            }
        }
    }

    private String lastInterestOf(Account a) {
        YearMonth ym = null;
        if (a instanceof SavingsAccount) ym = ((SavingsAccount) a).getLastInterestMonth();
        if (a instanceof InvestmentAccount) ym = ((InvestmentAccount) a).getLastInterestMonth();
        return ym == null ? null : ym.toString();
    }

    private List<Account> query(String sql, Object param) {
        List<Account> list = new ArrayList<>();
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (param instanceof Integer) ps.setInt(1, (Integer) param);
            else if (param != null) ps.setString(1, (String) param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(build(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read accounts: " + e.getMessage(), e);
        }
        for (Account a : list) {
            for (Transaction t : transactionDAO.findByAccount(a.getAccountNumber())) {
                a.loadTransaction(t);
            }
        }
        return list;
    }

    private Account build(ResultSet rs) throws SQLException {
        String type = rs.getString("account_type");
        String number = rs.getString("account_number");
        String branch = rs.getString("branch");
        BigDecimal balance = rs.getBigDecimal("balance");
        LocalDate opened = rs.getDate("open_date").toLocalDate();
        int customerId = rs.getInt("customer_id");
        String lim = rs.getString("last_interest_month");
        YearMonth lastInterest = (lim == null) ? null : YearMonth.parse(lim);

        switch (type) {
            case "SavingsAccount":
                return new SavingsAccount(number, branch, balance, opened, customerId, lastInterest);
            case "InvestmentAccount":
                return new InvestmentAccount(number, branch, balance, opened, customerId, lastInterest);
            case "ChequeAccount":
                return new ChequeAccount(number, branch, balance, opened, customerId,
                        rs.getString("company_name"), rs.getString("company_address"));
            default:
                throw new SQLException("Unknown account type: " + type);
        }
    }
}
