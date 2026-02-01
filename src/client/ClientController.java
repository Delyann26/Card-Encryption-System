package client;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class ClientController implements Initializable {
    @FXML
    private TextField usernameTextField;
    @FXML
    private TextField passwordTextField;
    @FXML
    private Button connectButton;

    @FXML
    private TextField cardNumberTextField;
    @FXML
    private TextField cryptogramTextField;
    @FXML
    private Button enrcyptButton;
    @FXML
    private Button decryptButton;

    private final ClientCore clientCore = new ClientCore();

    private static final String USERNAME_REGULAR_EXPRESSION = "^[A-Za-z][A-Za-z0-9_.]{2,19}$";
    private static final String PASSWORD_REGULAR_EXPRESSION = "^.{1,32}$";

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setCryptoUIEnabled(false, false);
    }

    @FXML
    private void setCryptoUIEnabled(boolean enc, boolean dec) {
        cardNumberTextField.setDisable(!enc);
        enrcyptButton.setDisable(!enc);
        cryptogramTextField.setDisable(!dec);
        decryptButton.setDisable(!dec);
    }

    @FXML
    void connectButtonClicked() {
        String username = usernameTextField.getText();
        String password = passwordTextField.getText();

        if (!username.matches(USERNAME_REGULAR_EXPRESSION) ||  !password.matches(PASSWORD_REGULAR_EXPRESSION)) {
            handleError(new IllegalArgumentException("Invalid username or password!"));
            return;
        }

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                clientCore.connect("localhost", 5555);
                clientCore.login(username, password);
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            setCryptoUIEnabled(true, true);

            usernameTextField.setDisable(true);
            passwordTextField.setDisable(true);
            connectButton.setDisable(true);
        });

        task.setOnFailed(e -> handleError(new Exception(task.getException().getMessage())));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    @FXML
    void encryptButtonClicked() {
        String cardNumber = cardNumberTextField.getText();
        if (cardNumber.isBlank()) {
            handleError(new IllegalArgumentException("Invalid card number!"));
            return;
        }

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return clientCore.encrypt(cardNumber);
            }
        };

        task.setOnSucceeded(e -> cryptogramTextField.setText(task.getValue()));
        task.setOnFailed(e -> handleError(new Exception(task.getException().getMessage())));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    @FXML
    void decryptButtonClicked() {
        String cryptogram = cryptogramTextField.getText();
        if (cryptogram == null || cryptogram.isBlank()) {
            handleError(new IllegalArgumentException("Invalid cryptogram!"));
            return;
        }

        Task<String> task = new Task<>() {
            @Override
            protected String call() throws Exception {
                return clientCore.decrypt(cryptogram);
            }
        };

        task.setOnSucceeded(e -> cardNumberTextField.setText(task.getValue()));
        task.setOnFailed(e -> handleError(new Exception(task.getException().getMessage())));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    public void shutdown() {
        try {
            clientCore.stopClient();
        } catch (Exception ignored) {
        }
    }

    private void handleError(Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText("Error");
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }

}
