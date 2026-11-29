package bank.dao;

import bank.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** All JDBC code for users: administrators, individual customers and business customers. */
public class UserDAO {

    private final AccountDAO accountDAO = new AccountDAO();

    private static final String SELECT =
            "SELECT u.user_id, u.username, u.password_hash, u.user_type, "
                    + "c.address, c.phone, c.first_name, c.surname, c.id_number, c.business_name, c.registration_number, "
                    + "a.staff_name "
                    + "FROM users u "
                    + "LEFT JOIN customers c ON c.user_id = u.user_id "
                    + "LEFT JOIN administrators a ON a.user_id = u.user_id ";

    /** CREATE: saves any kind of user and puts the new id on the object. */
    public void save(User u) {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                String type = (u instanceof Administrator) ? "ADMIN"
                        : (u instanceof IndividualCustomer) ? "INDIVIDUAL" : "BUSINESS";
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO users (username, password_hash, user_type) VALUES (?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, u.getUsername());
                    ps.setString(2, u.getPasswordHash());
                    ps.setString(3, type);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        u.setUserId(keys.getInt(1));
                    }
                }
                if (u instanceof Administrator) {
                    try (PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO administrators (user_id, staff_name) VALUES (?,?)")) {
                        ps.setInt(1, u.getUserId());
                        ps.setString(2, u.getDisplayName());
                        ps.executeUpdate();
                    }
                } else {
                    insertCustomer(con, (Customer) u);
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not save user: " + e.getMessage(), e);
        }
    }

    public boolean usernameExists(String username) {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT 1 FROM users WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not check username: " + e.getMessage(), e);
        }
    }

    /** READ one by username (used by login). Customers come with their accounts. Returns null if not found. */
    public User findByUsername(String username) {
        List<User> list = query("WHERE u.username = ?", username);
        return list.isEmpty() ? null : list.get(0);
    }

    /** READ one by id. Returns null if not found. */
    public User findById(int userId) {
        List<User> list = query("WHERE u.user_id = ?", userId);
        return list.isEmpty() ? null : list.get(0);
    }

    /** READ all customers (not administrators), each with their accounts. */
    public List<Customer> findAllCustomers() {
        List<Customer> customers = new ArrayList<>();
        for (User u : query("WHERE u.user_type <> 'ADMIN'", null)) {
            customers.add((Customer) u);
        }
        return customers;
    }

    /** UPDATE: the password hash, and for customers the contact/name details. */
    public void update(User u) {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement("UPDATE users SET password_hash = ? WHERE user_id = ?")) {
                    ps.setString(1, u.getPasswordHash());
                    ps.setInt(2, u.getUserId());
                    ps.executeUpdate();
                }
                if (u instanceof Administrator) {
                    try (PreparedStatement ps = con.prepareStatement("UPDATE administrators SET staff_name = ? WHERE user_id = ?")) {
                        ps.setString(1, u.getDisplayName());
                        ps.setInt(2, u.getUserId());
                        ps.executeUpdate();
                    }
                } else {
                    Customer c = (Customer) u;
                    try (PreparedStatement ps = con.prepareStatement(
                            "UPDATE customers SET address = ?, phone = ?, first_name = ?, surname = ?, business_name = ? WHERE user_id = ?")) {
                        ps.setString(1, c.getAddress());
                        ps.setString(2, c.getPhone());
                        if (c instanceof IndividualCustomer) {
                            ps.setString(3, ((IndividualCustomer) c).getFirstName());
                            ps.setString(4, ((IndividualCustomer) c).getSurname());
                            ps.setNull(5, Types.VARCHAR);
                        } else {
                            ps.setNull(3, Types.VARCHAR);
                            ps.setNull(4, Types.VARCHAR);
                            ps.setString(5, ((BusinessCustomer) c).getBusinessName());
                        }
                        ps.setInt(6, c.getUserId());
                        ps.executeUpdate();
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not update user: " + e.getMessage(), e);
        }
    }

    /** DELETE (a customer's accounts and history go with them) */
    public void delete(int userId) {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Could not delete user: " + e.getMessage(), e);
        }
    }

    // ---------- helpers ----------

    private void insertCustomer(Connection con, Customer c) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO customers (user_id, address, phone, first_name, surname, id_number, business_name, registration_number) "
                        + "VALUES (?,?,?,?,?,?,?,?)")) {
            ps.setInt(1, c.getUserId());
            ps.setString(2, c.getAddress());
            ps.setString(3, c.getPhone());
            if (c instanceof IndividualCustomer) {
                IndividualCustomer i = (IndividualCustomer) c;
                ps.setString(4, i.getFirstName());
                ps.setString(5, i.getSurname());
                ps.setString(6, i.getIdNumber());
                ps.setNull(7, Types.VARCHAR);
                ps.setNull(8, Types.VARCHAR);
            } else {
                BusinessCustomer b = (BusinessCustomer) c;
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
                ps.setString(7, b.getBusinessName());
                ps.setString(8, b.getRegistrationNumber());
            }
            ps.executeUpdate();
        }
    }

    private List<User> query(String where, Object param) {
        List<User> list = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + where + " ORDER BY u.user_id")) {
            if (param instanceof Integer) ps.setInt(1, (Integer) param);
            else if (param != null) ps.setString(1, (String) param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(build(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not read users: " + e.getMessage(), e);
        }
        for (User u : list) {
            if (u instanceof Customer) {
                Customer c = (Customer) u;
                for (Account a : accountDAO.findByCustomer(c.getUserId())) {
                    c.openAccount(a);
                }
            }
        }
        return list;
    }

    private User build(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String username = rs.getString("username");
        String hash = rs.getString("password_hash");
        switch (rs.getString("user_type")) {
            case "ADMIN":
                return new Administrator(id, username, hash, rs.getString("staff_name"));
            case "INDIVIDUAL":
                return new IndividualCustomer(id, username, hash, rs.getString("address"), rs.getString("phone"),
                        rs.getString("first_name"), rs.getString("surname"), rs.getString("id_number"));
            default:
                return new BusinessCustomer(id, username, hash, rs.getString("address"), rs.getString("phone"),
                        rs.getString("business_name"), rs.getString("registration_number"));
        }
    }
}
