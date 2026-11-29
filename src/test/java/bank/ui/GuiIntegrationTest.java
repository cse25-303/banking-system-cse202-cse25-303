package bank.ui;

import bank.*;
import bank.dao.AccountDAO;
import bank.dao.Database;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * GUI integration test. It drives the REAL JavaFX screens (types into fields, clicks buttons) and then checks
 * the database, so one run covers: boundary (GUI) -> controller -> core model -> JDBC DAO -> database.
 * It uses a throw-away in-memory database. Run this main class; every line should say PASS.
 */
public class GuiIntegrationTest {

    private static int passed = 0;
    private static int failed = 0;
    private static Stage stage;

    public static void main(String[] args) throws Exception {
        Database.useUrl("jdbc:h2:mem:guitest;DB_CLOSE_DELAY=-1");
        Ui.testMode = true;
        Platform.startup(() -> { });
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                runFlow();
            } catch (Throwable t) {
                t.printStackTrace();
                check("The test itself crashed: " + t, false);
            } finally {
                done.countDown();
            }
        });
        done.await(120, TimeUnit.SECONDS);
        Platform.exit();
        System.out.println();
        System.out.println("RESULT: " + passed + " passed, " + failed + " failed");
        System.exit(failed > 0 ? 1 : 0);
    }

    private static void runFlow() {
        stage = new Stage();
        MainApp app = new MainApp();
        app.start(stage);                       // initialises the database and shows the login screen
        AccountDAO accountDAO = new AccountDAO();

        System.out.println("== Registration through the GUI ==");
        check("G01 The login screen is shown first", button(root(), "Login") != null && button(root(), "Register") != null);
        button(root(), "Register").fire();
        check("G02 'Register' opens the registration screen", button(root(), "Back to Login") != null);
        type(field(root(), "First name"), "Gui");
        type(field(root(), "Surname"), "Tester");
        type(field(root(), "ID number"), "999888777");
        type(field(root(), "Address"), "Plot 1, Gaborone");
        type(field(root(), "Username"), "guiuser");
        type(field(root(), "Password"), "gui123");
        button(root(), "Register").fire();
        check("G03 Registering returns to the login screen", button(root(), "Login") != null);

        System.out.println("== Login through the GUI ==");
        type(promptField(root(), "Username"), "guiuser");
        type(promptField(root(), "Password"), "wrong");
        button(root(), "Login").fire();
        check("G04 A wrong password shows an error and stays on the login screen",
                hasText(root(), "Invalid username or password") && button(root(), "Login") != null);
        type(promptField(root(), "Password"), "gui123");
        button(root(), "Login").fire();
        check("G05 A correct login opens the customer's account screen", hasText(root(), "Welcome, Gui Tester"));

        System.out.println("== Open accounts through the GUI ==");
        openAccount(AccountType.SAVINGS, "1000.00");
        check("G06 Opening a Savings account through the dialog works", hasText(root(), "opened"));
        openAccount(AccountType.INVESTMENT, "400.00");
        check("G07 Investment below BWP 500 is refused with a message", hasText(root(), "at least BWP 500"));
        openAccount(AccountType.INVESTMENT, "1000.00");
        TableView<Account> accounts = tableOf(Account.class);
        check("G08 Both accounts appear in the accounts table", accounts.getItems().size() == 2);

        Account savings = pick(accounts, SavingsAccount.class);
        Account investment = pick(accounts, InvestmentAccount.class);
        check("G09 The database holds both accounts for this customer",
                accountDAO.findByNumber(savings.getAccountNumber()) != null
                        && accountDAO.findByNumber(investment.getAccountNumber()) != null);

        System.out.println("== Deposit and withdraw through the GUI ==");
        accounts.getSelectionModel().select(savings);
        type(promptField(root(), "Amount, e.g. 250.00"), "250.00");
        button(root(), "Deposit").fire();
        check("G10 Deposit through the GUI shows the new balance", hasText(root(), "Deposit successful. New balance: BWP 1250.00"));
        check("G11 The database balance of the Savings account is 1250.00",
                bal(accountDAO, savings).compareTo(new BigDecimal("1250.00")) == 0);

        type(promptField(root(), "Amount, e.g. 250.00"), "10.00");
        button(root(), "Withdraw").fire();
        check("G12 Withdrawing from Savings is refused on screen", hasText(root(), "not allowed"));
        check("G13 ...and the database balance did not change",
                bal(accountDAO, savings).compareTo(new BigDecimal("1250.00")) == 0);

        accounts = tableOf(Account.class);
        accounts.getSelectionModel().select(pick(accounts, InvestmentAccount.class));
        type(promptField(root(), "Amount, e.g. 250.00"), "300.00");
        button(root(), "Withdraw").fire();
        check("G14 Withdrawing from Investment works on screen", hasText(root(), "Withdrawal successful. New balance: BWP 700.00"));
        check("G15 The database balance of the Investment account is 700.00",
                bal(accountDAO, investment).compareTo(new BigDecimal("700.00")) == 0);

        type(promptField(root(), "Amount, e.g. 250.00"), "99999");
        button(root(), "Withdraw").fire();
        check("G16 Withdrawing more than the balance is refused on screen", hasText(root(), "Not enough money"));
        type(promptField(root(), "Amount, e.g. 250.00"), "abc");
        button(root(), "Deposit").fire();
        check("G17 A non-number amount gets a clear message", hasText(root(), "must be a number"));

        TableView<Transaction> history = tableOf(Transaction.class);
        check("G18 The history table shows the Investment account's lines (opening + withdrawal)", history.getItems().size() == 2);

        System.out.println("== Administrator through the GUI ==");
        button(root(), "Logout").fire();
        check("G19 Logout returns to the login screen", button(root(), "Login") != null);
        type(promptField(root(), "Username"), "admin");
        type(promptField(root(), "Password"), "admin123");
        button(root(), "Login").fire();
        check("G20 The administrator login opens the admin screen", hasText(root(), "Administrator: System Administrator"));
        TableView<Customer> customers = tableOf(Customer.class);
        check("G21 The admin sees the new customer in the list", customers.getItems().size() == 1);
        type(promptField(root(), "Search by name, username or account number"), "zzz");
        check("G22 Searching for something unknown shows no customers", tableOf(Customer.class).getItems().isEmpty());
        type(promptField(root(), "Search by name, username or account number"), "gui");
        check("G23 Searching 'gui' finds the customer again", tableOf(Customer.class).getItems().size() == 1);

        button(root(), "Run Monthly Interest").fire();
        check("G24 The interest run reports how many accounts were paid", hasText(root(), "2 account(s) received interest"));
        check("G25 Database: Savings earned 0.05% (1250.00 -> 1250.63)",
                bal(accountDAO, savings).compareTo(new BigDecimal("1250.63")) == 0);
        check("G26 Database: Investment earned 5% (700.00 -> 735.00)",
                bal(accountDAO, investment).compareTo(new BigDecimal("735.00")) == 0);
        Account savAfter = accountDAO.findByNumber(savings.getAccountNumber());
        check("G27 Database: the interest was recorded as an INTEREST transaction",
                savAfter.getTransactions().get(savAfter.getTransactions().size() - 1).getType() == TransactionType.INTEREST);

        System.out.println("== Customer sees the result ==");
        button(root(), "Logout").fire();
        type(promptField(root(), "Username"), "guiuser");
        type(promptField(root(), "Password"), "gui123");
        button(root(), "Login").fire();
        TableView<Account> again = tableOf(Account.class);
        check("G28 After the interest run the customer sees the new balances on screen",
                again.getItems().stream().anyMatch(a -> a.getBalance().compareTo(new BigDecimal("1250.63")) == 0)
                        && again.getItems().stream().anyMatch(a -> a.getBalance().compareTo(new BigDecimal("735.00")) == 0));
    }

    // ---------- driving the GUI ----------

    private static void openAccount(AccountType type, String deposit) {
        Platform.runLater(() -> {
            DialogPane pane = openDialog();
            Node content = pane.getContent();
            @SuppressWarnings("unchecked")
            ChoiceBox<AccountType> choice = (ChoiceBox<AccountType>) fieldIn(content, "Account type");
            choice.setValue(type);
            type((TextField) fieldIn(content, "Opening deposit"), deposit);
            ((Button) pane.lookupButton(ButtonType.OK)).fire();
        });
        button(root(), "Open Account").fire();      // the dialog opens here; the task above answers it
    }

    private static DialogPane openDialog() {
        for (Window w : Window.getWindows()) {
            if (w.isShowing() && w.getScene() != null && w.getScene().getRoot() instanceof DialogPane) {
                return (DialogPane) w.getScene().getRoot();
            }
        }
        throw new IllegalStateException("No dialog is open");
    }

    private static Parent root() { return stage.getScene().getRoot(); }

    private static void type(TextInputControl field, String text) { field.setText(text); }

    private static List<Node> all(Node start) {
        List<Node> out = new ArrayList<>();
        collect(start, out);
        return out;
    }

    private static void collect(Node n, List<Node> out) {
        out.add(n);
        if (n instanceof Parent) {
            for (Node c : ((Parent) n).getChildrenUnmodifiable()) collect(c, out);
        }
    }

    private static Button button(Node root, String text) {
        for (Node n : all(root)) {
            if (n instanceof Button && text.equals(((Button) n).getText())) return (Button) n;
        }
        return null;
    }

    private static TextInputControl promptField(Node root, String prompt) {
        for (Node n : all(root)) {
            if (n instanceof TextInputControl && prompt.equals(((TextInputControl) n).getPromptText())) {
                return (TextInputControl) n;
            }
        }
        throw new IllegalStateException("No field with prompt: " + prompt);
    }

    /** The control in the same grid row as the label (forms use a label on the left and the control on the right). */
    private static Node fieldIn(Node root, String label) {
        for (Node n : all(root)) {
            if (n instanceof Label && label.equals(((Label) n).getText()) && n.getParent() instanceof GridPane) {
                GridPane grid = (GridPane) n.getParent();
                int row = GridPane.getRowIndex(n) == null ? 0 : GridPane.getRowIndex(n);
                for (Node c : grid.getChildren()) {
                    int r = GridPane.getRowIndex(c) == null ? 0 : GridPane.getRowIndex(c);
                    int col = GridPane.getColumnIndex(c) == null ? 0 : GridPane.getColumnIndex(c);
                    if (r == row && col == 1) return c;
                }
            }
        }
        throw new IllegalStateException("No form field labelled: " + label);
    }

    private static TextInputControl field(Node root, String label) {
        return (TextInputControl) fieldIn(root, label);
    }

    private static boolean hasText(Node root, String part) {
        for (Node n : all(root)) {
            if (n instanceof Labeled && ((Labeled) n).getText() != null && ((Labeled) n).getText().contains(part)) return true;
        }
        return false;
    }

    /** The first table whose rows are of the given kind. */
    @SuppressWarnings("unchecked")
    private static <T> TableView<T> tableOf(Class<T> kind) {
        for (Node n : all(root())) {
            if (n instanceof TableView) {
                TableView<?> table = (TableView<?>) n;
                boolean matches = table.getItems().isEmpty() ? tableColumnsMatch(table, kind)
                        : kind.isInstance(table.getItems().get(0));
                if (matches) return (TableView<T>) table;
            }
        }
        throw new IllegalStateException("No table of " + kind.getSimpleName());
    }

    /** An empty table: tell Account, Transaction and Customer tables apart by their first column title. */
    private static boolean tableColumnsMatch(TableView<?> table, Class<?> kind) {
        String first = table.getColumns().get(0).getText();
        if (kind == Account.class) return first.equals("Account No.");
        if (kind == Transaction.class) return first.equals("Date");
        if (kind == Customer.class) return first.equals("ID");
        return false;
    }

    private static <T extends Account> Account pick(TableView<Account> table, Class<T> kind) {
        for (Account a : table.getItems()) {
            if (kind.isInstance(a)) return a;
        }
        throw new IllegalStateException("No " + kind.getSimpleName() + " in the table");
    }

    private static BigDecimal bal(AccountDAO dao, Account a) {
        return dao.findByNumber(a.getAccountNumber()).getBalance();
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + name);
        if (ok) passed++; else failed++;
    }
}
