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
import javafx.scene.control.Dialog;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.SQL.Pair;
import sys_software_project.client.UserFile;
import javafx.animation.AnimationTimer;

public class ClientUI extends Application {
    private static boolean connectionSuccess;
    private static Client clientInstance;
    private Client client;
    Stage primaryStage;
    public Controller controller;
    public boolean updateFiles = false;
    private String displayError = null;

    public void setDisplayError(String error) {
        this.displayError = error;
    }

    @SuppressWarnings("unchecked")
    public Dialog dialogWithTextField(String title, String header) {
        Dialog shareDialog = new Dialog();
        shareDialog.setTitle(title);
        shareDialog.setHeaderText(header);
        VBox content = new VBox();
        content.setStyle("-fx-padding: 10;");
        TextField usernameField = new TextField();
        content.getChildren().add(usernameField);

        shareDialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.OK);
        shareDialog.getDialogPane().getButtonTypes().add(javafx.scene.control.ButtonType.CANCEL);
        shareDialog.getDialogPane().setContent(content);

        shareDialog.setResultConverter(buttonType -> {
            if (buttonType == javafx.scene.control.ButtonType.OK) {
                return usernameField.getText();
            }
            return null;
        });
        return shareDialog;
    }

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
        this.controller = controller;
    }

    @Override
    public void start(Stage primaryStage) throws IOException, InterruptedException, ExecutionException {
        this.primaryStage = primaryStage;
        this.client = clientInstance;
        this.client.ui = this;

        // exit the program when the window is closed
        primaryStage.setOnCloseRequest(event -> {
            System.exit(0);
        });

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

        // Start the frame updater
        startFrameUpdater();
    }

    private void startFrameUpdater() {
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {

                if (displayError != null) {
                    dialogue("Error", displayError, "Error", Alert.AlertType.ERROR);
                    displayError = null;
                }

                if (updateFiles) {
                    updateFiles = false;
                    if (controller.getClass() == MainScreenController.class) {
                        MainScreenController ctrler = (MainScreenController) controller;
                        try {
                            ctrler.displayUserOwnedFiles();
                        }
                        catch (InterruptedException | ExecutionException e) {
                            e.printStackTrace();
                        }
                    }
                }
            }
        };
        timer.start();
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