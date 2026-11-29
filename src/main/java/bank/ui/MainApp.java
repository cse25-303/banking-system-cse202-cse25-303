package bank.ui;

import bank.Administrator;
import bank.Customer;
import bank.controller.AccountController;
import bank.controller.CustomerController;
import bank.controller.InterestController;
import bank.controller.LoginController;
import bank.dao.Database;
import bank.dao.SampleData;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Starts the application and moves between the four screens. */
public class MainApp extends Application {

    private Stage stage;
    private final LoginController loginController = new LoginController();
    private final CustomerController customerController = new CustomerController();

    @Override
    public void start(Stage primaryStage) {
        Database.init();
        stage = primaryStage;
        stage.setTitle("Banking System");
        showLoginView();
        stage.show();
    }

    public void showLoginView() {
        show(new LoginView(this, loginController).getRoot(), 420, 360);
    }

    public void showRegistrationView() {
        show(new RegistrationView(this, customerController).getRoot(), 520, 560);
    }

    public void showAccountView(Customer customer) {
        show(new AccountView(this, loginController, new AccountController(customer), customerController, customer).getRoot(), 1000, 600);
    }

    public void showAdminView(Administrator admin) {
        show(new AdminView(this, loginController, customerController, new InterestController(admin), admin).getRoot(), 1000, 620);
    }

    private void show(Parent root, double width, double height) {
        stage.setScene(new Scene(root, width, height));
        stage.centerOnScreen();
    }

    public static void main(String[] args) {
        Database.init();
        SampleData.seedIfEmpty();      // first run on a new machine or Codespace: insert the 10 sample customers
        launch(args);
    }
}
