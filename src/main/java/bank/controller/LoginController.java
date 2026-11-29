package bank.controller;

import bank.User;
import bank.dao.UserDAO;

/** Handles login, logout and changing your own password. */
public class LoginController {

    private final UserDAO userDAO = new UserDAO();
    private User currentUser;

    /** Returns the logged-in user (a Customer or an Administrator). Throws a clear message if login fails. */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Enter your username and password");
        }
        User user = userDAO.findByUsername(username.trim());
        if (user == null || !user.login(password)) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        currentUser = user;
        return user;
    }

    public void logout() {
        if (currentUser != null) {
            currentUser.logout();
        }
        currentUser = null;
    }

    /** Returns false if the old password is wrong. */
    public boolean changePassword(String oldPwd, String newPwd) {
        if (currentUser == null) {
            throw new IllegalStateException("Please log in first");
        }
        if (newPwd == null || newPwd.isEmpty()) {
            throw new IllegalArgumentException("Enter the new password");
        }
        if (!currentUser.changePassword(oldPwd, newPwd)) {
            return false;
        }
        userDAO.update(currentUser);
        return true;
    }

    public User getCurrentUser() {
        return currentUser;
    }
}
