package bank.ui;

import bank.controller.CustomerController;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Boundary class: the registration screen for a new individual or business customer. */
public class RegistrationView {

    private final VBox root = new VBox(12);
    private final ChoiceBox<String> cmbCustomerType = new ChoiceBox<>(FXCollections.observableArrayList("Individual", "Business"));
    private final TextField txtUsername = new TextField();
    private final PasswordField txtPassword = new PasswordField();
    private final TextField txtFirstName = new TextField();
    private final TextField txtSurname = new TextField();
    private final TextField txtIdNumber = new TextField();
    private final TextField txtBusinessName = new TextField();
    private final TextField txtRegNumber = new TextField();
    private final TextField txtAddress = new TextField();
    private final TextField txtPhone = new TextField();
    private final Label message = new Label();

    public RegistrationView(MainApp app, CustomerController controller) {
        Label title = new Label("Register as a New Customer");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        cmbCustomerType.setValue("Individual");
        txtFirstName.disableProperty().bind(cmbCustomerType.valueProperty().isNotEqualTo("Individual"));
        txtSurname.disableProperty().bind(cmbCustomerType.valueProperty().isNotEqualTo("Individual"));
        txtIdNumber.disableProperty().bind(cmbCustomerType.valueProperty().isNotEqualTo("Individual"));
        txtBusinessName.disableProperty().bind(cmbCustomerType.valueProperty().isNotEqualTo("Business"));
        txtRegNumber.disableProperty().bind(cmbCustomerType.valueProperty().isNotEqualTo("Business"));
        txtPhone.setPromptText("Optional for individuals");

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.addRow(0, new Label("I am registering as"), cmbCustomerType);
        form.addRow(1, new Label("First name"), txtFirstName);
        form.addRow(2, new Label("Surname"), txtSurname);
        form.addRow(3, new Label("ID number"), txtIdNumber);
        form.addRow(4, new Label("Business name"), txtBusinessName);
        form.addRow(5, new Label("Registration number"), txtRegNumber);
        form.addRow(6, new Label("Address"), txtAddress);
        form.addRow(7, new Label("Phone number"), txtPhone);
        form.addRow(8, new Label("Username"), txtUsername);
        form.addRow(9, new Label("Password"), txtPassword);

        Button btnRegister = new Button("Register");
        Button btnBack = new Button("Back to Login");
        btnRegister.setOnAction(e -> {
            try {
                String[] d = getFormData();
                if (d[0].equals("Individual")) {
                    controller.registerIndividual(d[1], d[2], d[3], d[4], d[8], d[5], d[9]);
                } else {
                    controller.registerBusiness(d[1], d[2], d[6], d[7], d[8], d[9]);
                }
                Ui.info("Registration successful. You can now log in.");
                app.showLoginView();
            } catch (Exception ex) {
                showMessage(Ui.msg(ex));
            }
        });
        btnBack.setOnAction(e -> app.showLoginView());

        HBox buttons = new HBox(10, btnRegister, btnBack);
        root.getChildren().addAll(title, form, buttons, message);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(20));
    }

    /** [type, username, password, firstName, surname, idNumber, businessName, regNumber, address, phone] */
    public String[] getFormData() {
        return new String[]{cmbCustomerType.getValue(), txtUsername.getText(), txtPassword.getText(),
                txtFirstName.getText(), txtSurname.getText(), txtIdNumber.getText(),
                txtBusinessName.getText(), txtRegNumber.getText(), txtAddress.getText(), txtPhone.getText()};
    }

    public void showMessage(String msg) { Ui.status(message, msg, false); }

    public Parent getRoot() { return root; }
}
