package bank.ui;

import bank.controller.LoginController;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.util.Optional;
import java.util.function.Function;

/** Small shared helpers for the views (tables, pop-ups). No business logic here. */
final class Ui {

    /** The automated GUI test sets this to true so pop-ups answer themselves instead of waiting for a click. */
    static boolean testMode = false;

    private Ui() { }

    static <T> TableColumn<T, String> col(String title, Function<T, String> f, double width) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cd -> new SimpleStringProperty(f.apply(cd.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    static String msg(Exception e) {
        return e.getMessage() == null ? e.toString() : e.getMessage();
    }

    static void status(Label label, String text, boolean ok) {
        label.setStyle("-fx-text-fill: " + (ok ? "green" : "red") + ";");
        label.setText(text);
    }

    static void info(String text) {
        if (testMode) return;
        Alert a = new Alert(Alert.AlertType.INFORMATION, text);
        a.setHeaderText(null);
        a.showAndWait();
    }

    static void error(String text) {
        if (testMode) return;
        Alert a = new Alert(Alert.AlertType.ERROR, text);
        a.setHeaderText(null);
        a.showAndWait();
    }

    /** "Are you sure?" pop-up. */
    static boolean confirm(String text) {
        if (testMode) return true;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        a.setTitle("Please confirm");
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    /** Pop-up with a hidden password box. Returns empty if cancelled. */
    static Optional<String> askPassword(String header) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Password");
        d.setHeaderText(header);
        PasswordField field = new PasswordField();
        field.setPromptText("New password");
        GridPane g = new GridPane();
        g.setPadding(new Insets(15));
        g.add(field, 0, 0);
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Optional<ButtonType> result = d.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            return Optional.of(field.getText());
        }
        return Optional.empty();
    }

    /** Change-my-password pop-up, used by customers and administrators. */
    static void changePassword(LoginController login) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle("Change Password");
        PasswordField oldPwd = new PasswordField();
        PasswordField newPwd = new PasswordField();
        PasswordField confirm = new PasswordField();
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        g.setPadding(new Insets(15));
        g.addRow(0, new Label("Old password"), oldPwd);
        g.addRow(1, new Label("New password"), newPwd);
        g.addRow(2, new Label("Confirm new password"), confirm);
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        d.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            if (!newPwd.getText().equals(confirm.getText())) {
                error("The new passwords do not match");
                return;
            }
            try {
                if (login.changePassword(oldPwd.getText(), newPwd.getText())) {
                    info("Your password was changed");
                } else {
                    error("The old password is wrong");
                }
            } catch (Exception ex) {
                error(msg(ex));
            }
        });
    }
}
