package bank.ui;

import bank.Administrator;
import bank.Customer;
import bank.User;
import bank.controller.LoginController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Boundary class: shows the login screen and collects the input. */
public class LoginView {

    private final VBox root = new VBox(12);
    private final TextField txtUsername = new TextField();
    private final PasswordField txtPassword = new PasswordField();
    private final Label message = new Label();

    public LoginView(MainApp app, LoginController controller) {
        Label title = new Label("Bank Login");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        txtUsername.setPromptText("Username");
        txtPassword.setPromptText("Password");
        txtUsername.setMaxWidth(260);
        txtPassword.setMaxWidth(260);

        Button btnLogin = new Button("Login");
        Button btnRegister = new Button("Register");
        HBox buttons = new HBox(10, btnLogin, btnRegister);
        buttons.setAlignment(Pos.CENTER);

        Runnable doLogin = () -> {
            try {
                User user = controller.login(getUsername(), getPassword());
                if (user instanceof Administrator) {
                    app.showAdminView((Administrator) user);
                } else {
                    app.showAccountView((Customer) user);
                }
            } catch (Exception ex) {
                showError(Ui.msg(ex));
            }
        };
        btnLogin.setOnAction(e -> doLogin.run());
        txtPassword.setOnAction(e -> doLogin.run());
        btnRegister.setOnAction(e -> app.showRegistrationView());

        root.getChildren().addAll(title, txtUsername, txtPassword, buttons, message);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));
    }

    public String getUsername() { return txtUsername.getText(); }

    public String getPassword() { return txtPassword.getText(); }

    public void showError(String msg) { Ui.status(message, msg, false); }

    public Parent getRoot() { return root; }
}
