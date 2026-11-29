package bank.ui;

import bank.Account;
import bank.AccountType;
import bank.Customer;
import bank.Transaction;
import bank.controller.AccountController;
import bank.controller.CustomerController;
import bank.controller.LoginController;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Boundary class: the customer's screen (accounts, balances, history, deposit, withdraw). */
public class AccountView {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AccountController accounts;
    private final CustomerController customers;
    private final Customer customer;
    private final BorderPane root = new BorderPane();
    private final TableView<Account> accountsTable = new TableView<>();
    private final TableView<Transaction> historyTable = new TableView<>();
    private final TextField txtAmount = new TextField();
    private final Label lblMessage = new Label();

    public AccountView(MainApp app, LoginController login, AccountController accounts,
                       CustomerController customers, Customer customer) {
        this.accounts = accounts;
        this.customers = customers;
        this.customer = customer;

        // ----- top bar -----
        Label welcome = new Label("Welcome, " + customer.getDisplayName());
        welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button btnDetails = new Button("My Details");
        Button btnPassword = new Button("Change Password");
        Button btnLogout = new Button("Logout");
        btnDetails.setOnAction(e -> updateDetailsDialog());
        btnPassword.setOnAction(e -> Ui.changePassword(login));
        btnLogout.setOnAction(e -> { login.logout(); app.showLoginView(); });
        HBox top = new HBox(10, welcome, spacer, btnDetails, btnPassword, btnLogout);
        top.setPadding(new Insets(12));
        top.setAlignment(Pos.CENTER_LEFT);

        // ----- accounts -----
        accountsTable.getColumns().add(Ui.col("Account No.", (Account a) -> a.getAccountNumber(), 110));
        accountsTable.getColumns().add(Ui.col("Type", (Account a) -> a.getClass().getSimpleName().replace("Account", ""), 85));
        accountsTable.getColumns().add(Ui.col("Branch", (Account a) -> a.getBranch(), 105));
        accountsTable.getColumns().add(Ui.col("Balance", (Account a) -> "BWP " + a.getBalance(), 110));
        accountsTable.setPlaceholder(new Label("No accounts yet. Click 'Open Account'."));
        accountsTable.getSelectionModel().selectedItemProperty().addListener((o, old, now) -> loadHistory());

        Label accountsTitle = new Label("My Accounts");
        accountsTitle.setStyle("-fx-font-weight: bold;");
        Button btnOpen = new Button("Open Account");
        btnOpen.setOnAction(e -> openAccountDialog());
        VBox left = new VBox(8, accountsTitle, accountsTable, btnOpen);
        VBox.setVgrow(accountsTable, Priority.ALWAYS);
        left.setPadding(new Insets(12));
        left.setPrefWidth(440);

        // ----- history -----
        historyTable.getColumns().add(Ui.col("Date", (Transaction t) -> t.getTimestamp().format(FMT), 125));
        historyTable.getColumns().add(Ui.col("Type", (Transaction t) -> t.getType().toString(), 85));
        historyTable.getColumns().add(Ui.col("Note", (Transaction t) -> t.getDescription(), 150));
        historyTable.getColumns().add(Ui.col("Amount", (Transaction t) -> t.getAmount().toString(), 80));
        historyTable.getColumns().add(Ui.col("Balance after", (Transaction t) -> t.getBalanceAfter().toString(), 95));
        historyTable.setPlaceholder(new Label("Select an account to see its history"));
        Label historyTitle = new Label("Transaction History (newest first)");
        historyTitle.setStyle("-fx-font-weight: bold;");
        VBox centre = new VBox(8, historyTitle, historyTable);
        VBox.setVgrow(historyTable, Priority.ALWAYS);
        centre.setPadding(new Insets(12));

        // ----- deposit / withdraw -----
        txtAmount.setPromptText("Amount, e.g. 250.00");
        Button btnDeposit = new Button("Deposit");
        Button btnWithdraw = new Button("Withdraw");
        btnDeposit.setOnAction(e -> transact(true));
        btnWithdraw.setOnAction(e -> transact(false));
        HBox actions = new HBox(10, new Label("Selected account:"), txtAmount, btnDeposit, btnWithdraw);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox bottom = new VBox(6, actions, lblMessage);
        bottom.setPadding(new Insets(12));

        root.setTop(top);
        root.setLeft(left);
        root.setCenter(centre);
        root.setBottom(bottom);
        showAccounts(accounts.getAccounts());
    }

    public Parent getRoot() { return root; }

    // ---------- what the controller results are shown with ----------

    public void showAccounts(List<Account> list) {
        String keep = selectedNumber();
        accountsTable.setItems(FXCollections.observableArrayList(list));
        for (Account a : list) {
            if (a.getAccountNumber().equals(keep)) accountsTable.getSelectionModel().select(a);
        }
        if (accountsTable.getSelectionModel().isEmpty() && !list.isEmpty()) {
            accountsTable.getSelectionModel().selectFirst();
        }
        loadHistory();
    }

    public void showHistory(List<Transaction> list) {
        List<Transaction> newestFirst = new ArrayList<>(list);
        Collections.reverse(newestFirst);
        historyTable.setItems(FXCollections.observableArrayList(newestFirst));
    }

    public void showMessage(String msg, boolean ok) { Ui.status(lblMessage, msg, ok); }

    // ---------- reading input and passing it on ----------

    private String selectedNumber() {
        Account a = accountsTable.getSelectionModel().getSelectedItem();
        return a == null ? null : a.getAccountNumber();
    }

    private void loadHistory() {
        String number = selectedNumber();
        if (number == null) {
            historyTable.setItems(FXCollections.observableArrayList());
            return;
        }
        try {
            showHistory(accounts.getHistory(number));
        } catch (Exception ex) {
            showMessage(Ui.msg(ex), false);
        }
    }

    private void transact(boolean isDeposit) {
        try {
            String number = selectedNumber();
            String amount = txtAmount.getText();
            if (number != null && !amount.trim().isEmpty()) {
                String question = (isDeposit ? "Deposit BWP " + amount.trim() + " into " : "Withdraw BWP " + amount.trim() + " from ") + number + "?";
                if (!Ui.confirm(question)) return;
            }
            BigDecimal balance = isDeposit ? accounts.deposit(number, amount) : accounts.withdraw(number, amount);
            txtAmount.clear();
            showAccounts(accounts.getAccounts());
            showMessage((isDeposit ? "Deposit" : "Withdrawal") + " successful. New balance: BWP " + balance, true);
        } catch (Exception ex) {
            showMessage(Ui.msg(ex), false);
        }
    }

    private void openAccountDialog() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Open Account");
        ChoiceBox<AccountType> type = new ChoiceBox<>(FXCollections.observableArrayList(AccountType.values()));
        type.setValue(AccountType.SAVINGS);
        TextField deposit = new TextField();
        deposit.setPromptText("Savings > 0, Investment min 500");
        TextField company = new TextField();
        TextField companyAddress = new TextField();
        company.setPromptText("Cheque account only");
        companyAddress.setPromptText("Cheque account only");
        company.disableProperty().bind(type.valueProperty().isNotEqualTo(AccountType.CHEQUE));
        companyAddress.disableProperty().bind(type.valueProperty().isNotEqualTo(AccountType.CHEQUE));

        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        g.setPadding(new Insets(15));
        g.addRow(0, new Label("Account type"), type);
        g.addRow(1, new Label("Opening deposit"), deposit);
        g.addRow(2, new Label("Employer name"), company);
        g.addRow(3, new Label("Employer address"), companyAddress);
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            try {
                Account a = accounts.openAccount(type.getValue(), deposit.getText(), company.getText(), companyAddress.getText());
                showAccounts(accounts.getAccounts());
                showMessage("Account " + a.getAccountNumber() + " opened", true);
            } catch (Exception ex) {
                showMessage(Ui.msg(ex), false);
            }
        });
    }

    private void updateDetailsDialog() {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("My Details");
        TextField address = new TextField(customer.getAddress());
        TextField phone = new TextField(customer.getPhone());
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        g.setPadding(new Insets(15));
        g.addRow(0, new Label("Address"), address);
        g.addRow(1, new Label("Phone number"), phone);
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            try {
                customers.updateDetails(customer, address.getText(), phone.getText());
                showMessage("Your details were updated", true);
            } catch (Exception ex) {
                showMessage(Ui.msg(ex), false);
            }
        });
    }
}
