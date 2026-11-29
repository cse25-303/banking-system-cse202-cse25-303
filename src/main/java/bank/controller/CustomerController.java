package bank.controller;

import bank.*;
import bank.dao.UserDAO;

import java.util.ArrayList;
import java.util.List;

/** Registering customers, updating their details, and the administrator's customer tools. */
public class CustomerController {

    private final UserDAO userDAO = new UserDAO();

    /** Phone is optional for a person. */
    public void registerIndividual(String username, String password, String firstName, String surname,
                                   String address, String idNumber, String phone) {
        String user = checkNewLogin(username, password);
        IndividualCustomer customer = new IndividualCustomer(0, user, User.hashPassword(password),
                need(address, "Address"), optional(phone),
                need(firstName, "First name"), need(surname, "Surname"), need(idNumber, "ID number"));
        userDAO.save(customer);
    }

    /** Everything is required for a business. */
    public void registerBusiness(String username, String password, String businessName, String registrationNumber,
                                 String address, String phone) {
        String user = checkNewLogin(username, password);
        BusinessCustomer customer = new BusinessCustomer(0, user, User.hashPassword(password),
                need(address, "Address"), need(phone, "Phone number"),
                need(businessName, "Business name"), need(registrationNumber, "Registration number"));
        userDAO.save(customer);
    }

    /** A customer changes their own contact details. */
    public void updateDetails(Customer customer, String address, String phone) {
        String newAddress = need(address, "Address");
        String newPhone = (customer instanceof BusinessCustomer) ? need(phone, "Phone number") : optional(phone);
        customer.setAddress(newAddress);
        customer.setPhone(newPhone);
        userDAO.update(customer);
    }

    /** Administrator: all customers with their accounts. */
    public List<Customer> getAllCustomers() {
        return userDAO.findAllCustomers();
    }

    /** Administrator: find customers by username, name or account number. */
    public List<Customer> search(String text) {
        List<Customer> all = userDAO.findAllCustomers();
        if (text == null || text.trim().isEmpty()) {
            return all;
        }
        String t = text.trim().toLowerCase();
        List<Customer> found = new ArrayList<>();
        for (Customer c : all) {
            boolean match = c.getUsername().toLowerCase().contains(t)
                    || c.getDisplayName().toLowerCase().contains(t);
            for (Account a : c.getAccounts()) {
                if (a.getAccountNumber().toLowerCase().contains(t)) {
                    match = true;
                }
            }
            if (match) {
                found.add(c);
            }
        }
        return found;
    }

    /** Administrator sets a new password for a customer who forgot theirs. */
    public void resetPassword(Administrator admin, int customerId, String newPassword) {
        if (admin == null) {
            throw new IllegalStateException("Administrators only");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            throw new IllegalArgumentException("Enter the new password");
        }
        User user = userDAO.findById(customerId);
        if (!(user instanceof Customer)) {
            throw new IllegalArgumentException("Customer not found");
        }
        user.resetPassword(newPassword);
        userDAO.update(user);
    }

    // ---------- helpers ----------

    private String checkNewLogin(String username, String password) {
        String user = need(username, "Username");
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required");
        }
        if (userDAO.usernameExists(user)) {
            throw new IllegalArgumentException("That username is already taken");
        }
        return user;
    }

    private String need(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " is required");
        }
        return value.trim();
    }

    private String optional(String value) {
        return value == null ? "" : value.trim();
    }
}
