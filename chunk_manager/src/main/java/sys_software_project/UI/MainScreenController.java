package sys_software_project.UI;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TitledPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.client.UserFile;

public class MainScreenController extends Controller {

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
    public void uploadBtnHandler() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Upload File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*"));
        fileChooser.setInitialDirectory(new java.io.File(System.getProperty("user.home")));
        File file = fileChooser.showOpenDialog(this.clientUI.primaryStage);

        if (file != null) {
            CompletableFuture<Object> onComplete = new CompletableFuture<>();
            client.uploadFile(file.getAbsolutePath(), onComplete);
            try {
                onComplete.get();
            }
            catch (InterruptedException | ExecutionException e) {

            }
            displayFiles();
        }
    }

    public void displayFiles() {

        if (filesPane.getChildren().size() > 0) {
            filesPane.getChildren().clear();
        }

        try {
            UserFile[] files = client.getUserFiles();
            if (files.length == 0) {
                uploadLabel.visibleProperty().setValue(true);
            }
            else {
                uploadLabel.visibleProperty().setValue(false);

                // render files in the UI
                HBox hBox = new HBox(10);
                hBox.paddingProperty().setValue(new javafx.geometry.Insets(10, 10, 10, 10));

                for (UserFile file : files) {
                    Label fileName = new Label(file.name);
                    fileName.setStyle("-fx-font-size: 10px;");
                    fileName.setMaxWidth(40);
                    fileName.setEllipsisString("...");
                    fileName.setWrapText(true);
                    fileName.setAlignment(javafx.geometry.Pos.CENTER);
                    FileVBox fileVBox = new FileVBox(file, 5);

                    fileVBox.setOnMouseClicked(event -> {
                        System.out.println(file.name);
                    });

                    ImageView imageIcon = new ImageView("file.png");
                    imageIcon.setFitHeight(50);
                    imageIcon.setFitWidth(30);

                    fileVBox.getChildren().add(imageIcon);
                    fileVBox.getChildren().add(fileName);
                    hBox.getChildren().add(fileVBox);
                }

                filesPane.getChildren().add(hBox);
            }
        }
        catch (ExecutionException | InterruptedException e) {
            uploadLabel.visibleProperty().setValue(true);
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        header.setText("Welcome " + client.username + "  Connected to: " + client.getIP() + ":" + client.getPort());
        displayFiles();

    }

}
