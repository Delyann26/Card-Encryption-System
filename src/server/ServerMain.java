package server;

import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class ServerMain extends Application {

    private static final int SERVER_PORT = 5555;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("ServerApp.fxml"));
        Parent root = loader.load();

        ServerAppController controller = loader.getController();
        ServerCore serverCore = new ServerCore();
        controller.setServerCore(serverCore);

        Task<Void> serverTask = serverCore.createStartServerTask(SERVER_PORT);
        Thread serverThread = new Thread(serverTask);
        serverThread.setDaemon(true); //we want this thread to be killed, when we exit from the panel
        serverThread.start();

        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Server (port " + SERVER_PORT + ")");
        primaryStage.setResizable(false);

        primaryStage.setOnCloseRequest(e -> serverCore.stopServer());

        primaryStage.show();
    }

}
