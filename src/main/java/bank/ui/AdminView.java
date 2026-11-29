package bank.ui;

import bank.Account;
import bank.Administrator;
import bank.Customer;
import bank.IndividualCustomer;
import bank.Transaction;
import bank.controller.CustomerController;
import bank.controller.InterestController;
import bank.controller.LoginController;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Boundary class: the administrator's screen (view/search customers, interest run, password reset). */
public class AdminView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CustomerController customers;
    private final InterestController interest;
    private final Administrator admin;
    private final BorderPane root = new BorderPane();
    private final TextField txtSearch = new TextField();
    private final TableView<Customer> customersTable = new TableView<>();
    private final TableView<Account> accountsTable = new TableView<>();
    private final TableView<Transaction> historyTable = new TableView<>();
    private final Label lblMessage = new Label();

    public AdminView(MainApp app, LoginController login, CustomerController customers,
                     InterestController interest, Administrator admin) {
        this.customers = customers;
        this.interest = interest;
        this.admin = admin;

        // ----- top bar -----
        Label welcome = new Label("Administrator: " + admin.getDisplayName());
        welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnPassword = new Button("Change My Password");
        Button btnLogout = new Button("Logout");
        btnPassword.setOnAction(e -> Ui.changePassword(login));
        btnLogout.setOnAction(e -> { login.logout(); app.showLoginView(); });
        HBox top = new HBox(10, welcome, spacer, btnPassword, btnLogout);
        top.setPadding(new Insets(12));
        top.setAlignment(Pos.CENTER_LEFT);

        // ----- customers (left) -----
        txtSearch.setPromptText("Search by name, username or account number");
        txtSearch.textProperty().addListener((o, old, now) -> reload());
        customersTable.getColumns().add(Ui.col("ID", (Customer c) -> String.valueOf(c.getUserId()), 40));
        customersTable.getColumns().add(Ui.col("Username", (Customer c) -> c.getUsername(), 105));
        customersTable.getColumns().add(Ui.col("Name", (Customer c) -> c.getDisplayName(), 150));
        customersTable.getColumns().add(Ui.col("Type", (Customer c) -> c instanceof IndividualCustomer ? "Individual" : "Business", 80));
        customersTable.getColumns().add(Ui.col("Accounts", (Customer c) -> String.valueOf(c.getAccounts().size()), 65));
        customersTable.getSelectionModel().selectedItemProperty().addListener((o, old, now) -> showAccountsOf(now));
        Label customersTitle = new Label("Customers");
        customersTitle.setStyle("-fx-font-weight: bold;");
        VBox left = new VBox(8, customersTitle, txtSearch, customersTable);
        VBox.setVgrow(customersTable, Priority.ALWAYS);
        left.setPadding(new Insets(12));
        left.setPrefWidth(470);

        // ----- accounts and history (centre) -----
        accountsTable.getColumns().add(Ui.col("Account No.", (Account a) -> a.getAccountNumber(), 110));
        accountsTable.getColumns().add(Ui.col("Type", (Account a) -> a.getClass().getSimpleName().replace("Account", ""), 85));
        accountsTable.getColumns().add(Ui.col("Balance", (Account a) -> "BWP " + a.getBalance(), 110));
        accountsTable.setPlaceholder(new Label("Select a customer"));
        accountsTable.setPrefHeight(180);
        accountsTable.getSelectionModel().selectedItemProperty().addListener((o, old, now) -> showHistory(now));

        historyTable.getColumns().add(Ui.col("Date", (Transaction t) -> t.getTimestamp().format(FMT), 125));
        historyTable.getColumns().add(Ui.col("Type", (Transaction t) -> t.getType().toString(), 85));
        historyTable.getColumns().add(Ui.col("Amount", (Transaction t) -> t.getAmount().toString(), 80));
        historyTable.getColumns().add(Ui.col("Balance after", (Transaction t) -> t.getBalanceAfter().toString(), 95));
        historyTable.setPlaceholder(new Label("Select an account (view only)"));

        Label accountsTitle = new Label("Accounts of the selected customer");
        accountsTitle.setStyle("-fx-font-weight: bold;");
        Label historyTitle = new Label("History of the selected account (newest first)");
        historyTitle.setStyle("-fx-font-weight: bold;");
        VBox centre = new VBox(8, accountsTitle, accountsTable, historyTitle, historyTable);
        VBox.setVgrow(historyTable, Priority.ALWAYS);
        centre.setPadding(new Insets(12));

        // ----- bottom: admin actions -----
        Button btnInterest = new Button("Run Monthly Interest");
        Button btnReset = new Button("Reset Customer Password");
        btnInterest.setOnAction(e -> runInterest());
        btnReset.setOnAction(e -> resetPassword());
        HBox actions = new HBox(10, btnInterest, btnReset);
        VBox bottom = new VBox(6, actions, lblMessage);
        bottom.setPadding(new Insets(12));

        root.setTop(top);
        root.setLeft(left);
        root.setCenter(centre);
        root.setBottom(bottom);
        reload();
    }

    public Parent getRoot() { return root; }

    // ---------- what the controller results are shown with ----------

    public void showCustomers(List<Customer> list) {
        customersTable.setItems(FXCollections.observableArrayList(list));
        showAccountsOf(null);
    }

    public void showInterestResult(int count) {
        Ui.status(lblMessage, count + " account(s) received interest", true);
    }

    // ---------- reading input and passing it on ----------

    private void reload() {
        try {
            showCustomers(customers.search(txtSearch.getText()));
        } catch (Exception ex) {
            Ui.status(lblMessage, Ui.msg(ex), false);
        }
    }

    private void showAccountsOf(Customer c) {
        accountsTable.setItems(FXCollections.observableArrayList(c == null ? new ArrayList<Account>() : c.getAccounts()));
        showHistory(null);
    }

    private void showHistory(Account a) {
        if (a == null) {
            historyTable.setItems(FXCollections.observableArrayList());
            return;
        }
        List<Transaction> newestFirst = new ArrayList<>(a.getTransactions());
        Collections.reverse(newestFirst);
        historyTable.setItems(FXCollections.observableArrayList(newestFirst));
    }

    private void runInterest() {
        if (!Ui.confirm("Pay this month's interest to all eligible accounts now?")) return;
        try {
            int paid = interest.runMonthlyInterest();
            reload();
            showInterestResult(paid);
        } catch (Exception ex) {
            Ui.status(lblMessage, Ui.msg(ex), false);
        }
    }

    private void resetPassword() {
        Customer selected = customersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.status(lblMessage, "Select a customer first", false);
            return;
        }
        Ui.askPassword("New password for " + selected.getDisplayName()).ifPresent(pwd -> {
            try {
                customers.resetPassword(admin, selected.getUserId(), pwd);
                Ui.status(lblMessage, "Password reset for " + selected.getUsername(), true);
            } catch (Exception ex) {
                Ui.status(lblMessage, Ui.msg(ex), false);
            }
        });
    }
}
