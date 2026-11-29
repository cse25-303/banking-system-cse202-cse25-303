package bank.dao;

import bank.Transaction;
import bank.TransactionStatus;
import bank.TransactionType;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Saves and reads the history lines of an account. Transactions are never edited, so there is no update. */
public class TransactionDAO {

    /** CREATE using a connection that the caller controls (so it can be part of a bigger all-or-nothing save). */
    public void insert(Connection con, Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions (account_number, txn_type, description, txn_status, amount, balance_after, created_at) "
                + "VALUES (?,?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getAccountNumber());
            ps.setString(2, t.getType().name());
            ps.setString(3, t.getDescription());
            ps.setString(4, t.getStatus().name());
            ps.setBigDecimal(5, t.getAmount());
            ps.setBigDecimal(6, t.getBalanceAfter());
            ps.setTimestamp(7, Timestamp.valueOf(t.getTimestamp()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) t.setTransactionId(keys.getInt(1));
            }
        }
    }

    /** CREATE on its own. */
    public void save(Transaction t) {
        try (Connection con = Database.getConnection()) {
            insert(con, t);
        } catch (SQLException e) {
            throw new RuntimeException("Could not save transaction: " + e.getMessage(), e);
        }
    }

    /** READ: the history of one account, oldest first. */
    public List<Transaction> findByAccount(String accountNumber) {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT * FROM transactions WHERE account_number = ? ORDER BY created_at, transaction_id";
        try (Connection con = Database.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Transaction(
                            rs.getInt("transaction_id"),
                            rs.getString("account_number"),
                            TransactionType.valueOf(rs.getString("txn_type")),
                            rs.getString("description"),
                            TransactionStatus.valueOf(rs.getString("txn_status")),
                            rs.getBigDecimal("amount"),
                            rs.getTimestamp("created_at").toLocalDateTime(),
                            rs.getBigDecimal("balance_after")));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read transactions: " + e.getMessage(), e);
        }
        return list;
    }
}
