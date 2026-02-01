package client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;


public class ClientMain extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ClientApp.fxml"));
        Parent root = loader.load();

        ClientController controller = loader.getController();

        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Client App");
        primaryStage.setResizable(false);

        primaryStage.setOnCloseRequest(e -> {
            controller.shutdown();
        });

        primaryStage.show();
    }
}
