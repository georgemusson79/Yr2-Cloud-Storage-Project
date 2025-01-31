package sys_software_project.UI;

import java.io.IOException;
import java.sql.SQLException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.SQL.Pair;
import sys_software_project.client.UserFile;

public class ClientUI extends Application {
    private static boolean connectionSuccess;
    private static Client clientInstance;
    private Client client;
    Stage primaryStage;

    public static void dialogue(String headerMsg, String contentMsg, String title, Alert.AlertType type) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);
        alert.showAndWait();

    }

    public void setScene(String fxml, Controller controller) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
        controller.clientUI = this;
        loader.setController(controller);
        Parent root = loader.load();
        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    @Override
    public void start(Stage primaryStage) throws IOException, InterruptedException, ExecutionException {
        this.primaryStage = primaryStage;
        this.client = clientInstance;
        if (connectionSuccess) {
            try {
                Pair<String, String> login = client.db.fetchLastLogin();

                // attempt to login with the last login credentials
                // on failure, show login screen
                if (login.first != null && login.second != null) {
                    boolean res = client.login(login.first, login.second);
                    if (res) {
                        this.setScene("/MainScreen.fxml", new MainScreenController(client));
                    }
                    else {
                        this.setScene("/Login.fxml", new LoginController(client));
                    }
                }
                else {
                    this.setScene("/Login.fxml", new LoginController(client));
                }
            }
            catch (SQLException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
                this.setScene("/Login.fxml", new LoginController(client));

            }

        }
        else {
            dialogue("Error", "Unable to connect to server at IP " + client.getIP() + " on port " + client.getPort() + " Shutting down.", "Error", Alert.AlertType.ERROR);
            System.exit(1);
        }

    }

    public static void setClientInstance(Client client) {
        clientInstance = client;
    }

    public ClientUI() {

    }

    public static void init(boolean connectionSuccess) {
        ClientUI.connectionSuccess = connectionSuccess;
        launch();
    }

    public static void main(String[] args) {
        launch();
    }
}