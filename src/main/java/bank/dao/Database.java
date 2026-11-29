package bank.dao;

import bank.Administrator;
import bank.User;

import java.sql.*;

/** Opens connections, creates the tables and makes sure the default administrator exists. */
public class Database {

    private static String url = "jdbc:h2:./data/bankdb";

    /** Tests use this to switch to a throw-away in-memory database. */
    public static void useUrl(String newUrl) {
        url = newUrl;
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    /** Creates the tables (if missing) and the default administrator: admin / admin123 */
    public static void init() {
        try (Connection con = getConnection(); Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "user_id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "username VARCHAR(50) NOT NULL UNIQUE,"
                    + "password_hash VARCHAR(64) NOT NULL,"
                    + "user_type VARCHAR(12) NOT NULL)");

            st.execute("CREATE TABLE IF NOT EXISTS customers ("
                    + "user_id INT PRIMARY KEY,"
                    + "address VARCHAR(150),"
                    + "phone VARCHAR(20),"
                    + "first_name VARCHAR(50),"
                    + "surname VARCHAR(50),"
                    + "id_number VARCHAR(20),"
                    + "business_name VARCHAR(100),"
                    + "registration_number VARCHAR(30),"
                    + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE)");

            st.execute("CREATE TABLE IF NOT EXISTS administrators ("
                    + "user_id INT PRIMARY KEY,"
                    + "staff_name VARCHAR(100) NOT NULL,"
                    + "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE)");

            st.execute("CREATE TABLE IF NOT EXISTS accounts ("
                    + "account_number VARCHAR(20) PRIMARY KEY,"
                    + "customer_id INT NOT NULL,"
                    + "account_type VARCHAR(30) NOT NULL,"
                    + "branch VARCHAR(50),"
                    + "balance DECIMAL(15,2) NOT NULL,"
                    + "open_date DATE NOT NULL,"
                    + "last_interest_month VARCHAR(7),"
                    + "company_name VARCHAR(100),"
                    + "company_address VARCHAR(150),"
                    + "FOREIGN KEY (customer_id) REFERENCES customers(user_id) ON DELETE CASCADE)");

            st.execute("CREATE TABLE IF NOT EXISTS transactions ("
                    + "transaction_id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "account_number VARCHAR(20) NOT NULL,"
                    + "txn_type VARCHAR(20) NOT NULL,"
                    + "description VARCHAR(150),"
                    + "txn_status VARCHAR(20) NOT NULL,"
                    + "amount DECIMAL(15,2) NOT NULL,"
                    + "balance_after DECIMAL(15,2) NOT NULL,"
                    + "created_at TIMESTAMP NOT NULL,"
                    + "FOREIGN KEY (account_number) REFERENCES accounts(account_number) ON DELETE CASCADE)");
        } catch (SQLException e) {
            throw new RuntimeException("Could not set up the database: " + e.getMessage(), e);
        }

        UserDAO users = new UserDAO();
        if (!users.usernameExists("admin")) {
            users.save(new Administrator(0, "admin", User.hashPassword("admin123"), "System Administrator"));
        }
    }
}
