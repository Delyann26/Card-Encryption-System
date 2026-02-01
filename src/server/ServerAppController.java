package server;

import javafx.concurrent.Task;
import model.Rights;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class ServerAppController implements Initializable {

    @FXML
    private Label activeClients;
    @FXML
    private Circle circle;

    @FXML
    private TextField usernameField;
    @FXML
    private TextField passwordField;
    @FXML
    private Button addButton;
    @FXML
    private Button removeButton;
    @FXML
    private CheckBox canEncryptCheckBox;
    @FXML
    private CheckBox canDecryptCheckBox;
    @FXML
    private Button saveUsersButton;
    @FXML
    private Button exportSortedByCipherButton;
    @FXML
    private Button exportSortedByCardButton;
    @FXML
    private Button showAllUsersButton;

    @FXML
    private TextArea textArea;

    private ServerCore serverCore;

    private static final String USERNAME_REGULAR_EXPRESSION = "^[A-Za-z][A-Za-z0-9_.]{2,19}$";
    private static final String PASSWORD_REGULAR_EXPRESSION = "^.{1,64}$";

    public void setServerCore(ServerCore serverCore) {
        if(serverCore == null){
            throw new NullPointerException("Server core cannot be null!");
        }
        this.serverCore = serverCore;
        this.serverCore.setOnActiveClientsChanged(count ->
                Platform.runLater(() -> {
                    activeClients.setText(String.valueOf(count));
                    circle.setFill(count > 0 ? Color.LIMEGREEN : Color.GRAY);
                })
        );
        this.serverCore.setOnLog(msg ->
                Platform.runLater(() -> textArea.appendText(msg + "\n"))
        );
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        activeClients.setText("0");
        circle.setFill(Color.GRAY);
        canEncryptCheckBox.setSelected(false);
        canDecryptCheckBox.setSelected(false);
    }

    @FXML
    void addButtonClicked(ActionEvent event) {
        try {
            String username = usernameField.getText();
            String password = passwordField.getText();
            if (!username.matches(USERNAME_REGULAR_EXPRESSION) ||  !password.matches(PASSWORD_REGULAR_EXPRESSION)) {
                throw new IllegalArgumentException("Invalid username or password!");
            }
            List<Rights> rightsList = new ArrayList<>(2);
            rightsList.add(canEncryptCheckBox.isSelected() ? Rights.CAN_ENCRYPT : Rights.CANNOT_ENCRYPT);
            rightsList.add(canDecryptCheckBox.isSelected() ? Rights.CAN_DECRYPT : Rights.CANNOT_DECRYPT);
            serverCore.registerUser(username, password, rightsList);
        } catch (Exception e) {
            handleError(e);
        }
    }

    @FXML
    void removeButtonClicked(ActionEvent event) {
        try {
            String username = usernameField.getText();
            if (!username.matches(USERNAME_REGULAR_EXPRESSION)) {
                throw new IllegalArgumentException("Invalid username!");
            }
            serverCore.removeUser(username);
        } catch (Exception e) {
            handleError(e);
        }
    }

    @FXML
    void saveUsersButtonClicked(ActionEvent event) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                serverCore.saveUsers();
                return null;
            }
        };

        task.setOnFailed(e ->
                handleError(new Exception(task.getException()))
        );

        Thread t = new Thread(task);
        t.start();
    }

    @FXML
    void showAllUsersButtonClicked(ActionEvent event) {
        String s = serverCore.getUserStorage().toString() + "\n";
        textArea.appendText(s);
    }

    @FXML
    void exportSortedByCipherButtonClicked(ActionEvent event) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                serverCore.exportSortedByCryptogram();
                return null;
            }
        };

        task.setOnSucceeded(e->
                textArea.appendText("Exported sorted cryptograms.\n")
        );
        task.setOnFailed(e->
                handleError(new Exception(task.getException().getMessage()))
        );

        Thread t = new Thread(task);
        t.start();
    }

    @FXML
    void exportSortedByCardButtonClicked(ActionEvent event) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                serverCore.exportSortedByCardNumbers();
                return null;
            }
        };

        task.setOnSucceeded(e->
                textArea.appendText("Exported sorted cards.\n"));

        task.setOnFailed(e->
                handleError(new Exception(task.getException().getMessage()))
        );

        Thread t = new Thread(task);
        t.start();
    }

    private void handleError(Exception e) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(e.getMessage());
        alert.showAndWait();
    }
}
