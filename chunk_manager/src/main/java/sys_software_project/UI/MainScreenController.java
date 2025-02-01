package sys_software_project.UI;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TitledPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.client.UserFile;

public class MainScreenController extends Controller {

    private String currentlySelectedFile;

    @FXML
    private TitledPane header;

    @FXML
    private Label uploadLabel;

    @FXML
    private AnchorPane filesPane;

    MainScreenController(Client client) {
        super(client);
    }

    @FXML
    public void downloadBtnHandler() throws IOException {
        if (currentlySelectedFile == null) {
            ClientUI.dialogue("No file selected", "Please select a file to download", "Error", javafx.scene.control.Alert.AlertType.ERROR);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Download File");
        fileChooser.setInitialFileName(currentlySelectedFile);
        fileChooser.setInitialDirectory(new java.io.File(System.getProperty("user.home")));
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*"));
        File downloadLocation = fileChooser.showSaveDialog(this.clientUI.primaryStage);
        if (downloadLocation != null) {
            String downloadPath = downloadLocation.getAbsolutePath();
            this.client.downloadFile(downloadPath, currentlySelectedFile, client.username);
        }
    }

    @FXML
    public void logoutHandler() throws IOException {
        this.client.logout();
        clientUI.setScene("/Login.fxml", new LoginController(client));
    }

    @FXML
    public void uploadBtnHandler() throws IOException {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Upload File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*"));
        fileChooser.setInitialDirectory(new java.io.File(System.getProperty("user.home")));
        List<File> files = fileChooser.showOpenMultipleDialog(this.clientUI.primaryStage);

        // TODO: fix bug where server crashes if file is 0kb

        for (File file : files) {

            if (file != null) {
                client.uploadFile(file.getAbsolutePath());
                try {
                    Thread.sleep(200);
                }
                catch (InterruptedException e) {

                }
            }
        }
    }

    public void displayFiles(UserFile[] files) {
        if (filesPane.getChildren().size() > 0) {
            filesPane.getChildren().clear();
        }

        if (files.length == 0) {
            uploadLabel.visibleProperty().setValue(true);
        }
        else {
            uploadLabel.visibleProperty().setValue(false);

            ScrollPane scrollPane = new ScrollPane();
            scrollPane.setFitToWidth(true);
            scrollPane.setPannable(true);

            // render files in the UI
            FlowPane flowPane = new FlowPane();
            flowPane.setHgap(10);
            flowPane.setVgap(10);
            flowPane.setPadding(new javafx.geometry.Insets(10, 10, 10, 10));
            scrollPane.setContent(flowPane);
            filesPane.getChildren().add(scrollPane);
            AnchorPane.setTopAnchor(scrollPane, 0.0);
            AnchorPane.setBottomAnchor(scrollPane, 0.0);
            AnchorPane.setLeftAnchor(scrollPane, 0.0);
            AnchorPane.setRightAnchor(scrollPane, 0.0);

            for (UserFile file : files) {
                Label fileName = new Label(file.name);
                fileName.setStyle("-fx-font-size: 10px;");
                fileName.setMaxWidth(40);
                fileName.setEllipsisString("...");
                fileName.setWrapText(true);
                fileName.setAlignment(javafx.geometry.Pos.CENTER);
                FileVBox fileVBox = new FileVBox(file, 5);

                fileVBox.setOnMouseClicked(event -> {
                    this.currentlySelectedFile = file.name;
                });

                ImageView imageIcon = new ImageView("file.png");
                imageIcon.setFitHeight(50);
                imageIcon.setFitWidth(30);

                fileVBox.getChildren().add(imageIcon);
                fileVBox.getChildren().add(fileName);
                flowPane.getChildren().add(fileVBox);
            }

        }

    }

    public void displayUserOwnedFiles() throws InterruptedException, ExecutionException {
        this.displayFiles(this.client.getuserOwnedFiles());
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        header.setText("Welcome " + client.username + "  Connected to: " + client.getIP() + ":" + client.getPort());
        try {
            displayUserOwnedFiles();
        }
        catch (InterruptedException | ExecutionException e) {

        }

    }

}
