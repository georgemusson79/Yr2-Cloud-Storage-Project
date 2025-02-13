package sys_software_project.UI;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutionException;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.client.UserFile;

public class MainScreenController extends Controller {

    private String switchView = "user files";

    private UserFile currentlySelectedFile;

    @FXML
    private Label adminLabel;

    @FXML
    private Button createUserButton;

    @FXML
    private Button deleteUserButton;

    @FXML
    private TextArea cmdOutput;

    @FXML
    private TextField commandEntry;

    @FXML
    private TitledPane header;

    @FXML
    private Label uploadLabel;

    @FXML
    private AnchorPane filesPane;

    @FXML
    private Label switchViewLabel;

    private void setAdminControlsVisible(boolean visible) {
        adminLabel.visibleProperty().setValue(visible);
        createUserButton.visibleProperty().setValue(visible);
        deleteUserButton.visibleProperty().setValue(visible);
    }

    MainScreenController(Client client) {
        super(client);

    }

    @SuppressWarnings("unchecked")
    @FXML
    public void createUserHandler() {
        Dialog d = new Dialog<>();
        d.setTitle("Create User");
        d.setHeaderText("Enter the username and password for the user");
        Label usernameLabel = new Label("Username");
        Label passwordLabel = new Label("Password");
        TextField usernameField = new TextField();
        PasswordField passwordField = new PasswordField();
        CheckBox adminCheckBox = new CheckBox("Admin");
        VBox vbox = new VBox();
        vbox.getChildren().addAll(usernameLabel, usernameField, passwordLabel, passwordField, adminCheckBox);
        d.getDialogPane().setContent(vbox);
        d.getDialogPane().getButtonTypes().addAll(javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
        d.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                String username = usernameField.getText();
                String password = passwordField.getText();
                boolean isAdmin = adminCheckBox.isSelected();
                if (username.isEmpty() || password.isEmpty()) {
                    ClientUI.dialogue("Error", "Please fill in all fields", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                }
                else {
                    boolean res = false;
                    try {
                        res = this.client.register(username, password, isAdmin);
                    }
                    catch (InterruptedException | ExecutionException e) {
                        // TODO Auto-generated catch block
                        e.printStackTrace();
                    }
                    if (res) {
                        ClientUI.dialogue("User created", "User " + username + " has been created", "Success", javafx.scene.control.Alert.AlertType.INFORMATION);
                    }
                    else {
                        ClientUI.dialogue("Error", "An error occurred while creating the user", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                    }
                }
            }
        });

    }

    @SuppressWarnings("unchecked")
    @FXML
    public void deleteUserHandler() throws ExecutionException {
        Dialog d = clientUI.dialogWithTextField("Delete User", "Enter the username of the user you want to delete");
        d.showAndWait().ifPresent(response -> {
            if (response != null) {
                String username = response.toString();
                if (username.isEmpty()) {
                    ClientUI.dialogue("Error", "Username cannot be empty", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                }

                else if (username.equals(client.username)) {
                    ClientUI.dialogue("Invalid username", "Cannot delete yourself", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                }

                else {
                    boolean res = false;
                    res = this.client.deleteUser(username);
                    if (res) {
                        ClientUI.dialogue("User deleted", "User " + username + " has been deleted", "Success", javafx.scene.control.Alert.AlertType.INFORMATION);
                    }
                    else {
                        ClientUI.dialogue("Error", "An error occurred while deleting the user", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                    }
                }
            }
        });

    }

    @FXML
    public void submitCommandBtnHandler() {

        String[] validCommands = { "mv", "cp", "ls", "mkdir", "ps", "whoami", "tree", "nano" };

        String command = commandEntry.getText();

        boolean valid = false;
        for (String validCommand : validCommands) {
            if (command.toLowerCase().startsWith(validCommand)) {
                valid = true;
                if (command.toLowerCase().startsWith("nano")) {
                    command = command.replace("nano", "terminator -e nano");
                }

                break;
            }
        }

        if (command.isEmpty()) {
            ClientUI.dialogue("Error", "Please enter a command", "Error", javafx.scene.control.Alert.AlertType.ERROR);
        }

        else if (!valid) {
            ClientUI.dialogue("Invalid command", "Invalid command entered", "Error", javafx.scene.control.Alert.AlertType.ERROR);

        }

        else {
            String os = System.getProperty("os.name").toLowerCase();
            List<String> cmdList = new ArrayList<>();

            if (os.contains("linux") || os.contains("mac")) {
                cmdList.add("bash");
                cmdList.add("-c");
                cmdList.add(command);
            }
            else {
                cmdList.add("cmd.exe");
                cmdList.add("/c");
                cmdList.add(command);
            }

            ProcessBuilder processBuilder = new ProcessBuilder(cmdList);
            try {
                cmdOutput.clear();
                Process process = processBuilder.start();
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    cmdOutput.appendText(line + "\n");
                }

                process.waitFor();
                int exitCode = process.exitValue();
                ClientUI.dialogue("Command executed", "Command executed with exit code " + exitCode, "Success", javafx.scene.control.Alert.AlertType.INFORMATION);

            }
            catch (IOException | InterruptedException e) {
                ClientUI.dialogue("Error", "An error occurred while executing the command", "Error", javafx.scene.control.Alert.AlertType.ERROR);
            }

        }

    }

    @FXML
    public void downloadBtnHandler() throws IOException {
        if (currentlySelectedFile == null) {
            ClientUI.dialogue("No file selected", "Please select a file to download", "Error", javafx.scene.control.Alert.AlertType.ERROR);
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Download File");
        fileChooser.setInitialFileName(currentlySelectedFile.name);
        fileChooser.setInitialDirectory(new java.io.File(System.getProperty("user.home")));
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("All Files", "*.*"));
        File downloadLocation = fileChooser.showSaveDialog(this.clientUI.primaryStage);
        if (downloadLocation != null) {
            String downloadPath = downloadLocation.getAbsolutePath();

            String res = this.client.downloadFile(downloadPath, currentlySelectedFile.name, currentlySelectedFile.owner);

            if (res == null) {
                Platform.runLater(() -> ClientUI.dialogue("File downloaded", "The file has been downloaded to " + downloadPath, "Success", AlertType.INFORMATION));
            }

        }

    }

    @FXML
    public void deleteBtnHandler() {
        if (currentlySelectedFile == null) {
            ClientUI.dialogue("No file selected", "Please select a file to delete", "Error", javafx.scene.control.Alert.AlertType.ERROR);
            return;
        }

        boolean res = this.client.deleteFile(currentlySelectedFile.owner, currentlySelectedFile.name);
        if (res) {
            ClientUI.dialogue("File deleted", "The file has been deleted", "Success", javafx.scene.control.Alert.AlertType.INFORMATION);
            try {
                currentlySelectedFile = null;
                displayUserOwnedFiles();
            }
            catch (InterruptedException | ExecutionException e) {

            }
        }
        else {
            ClientUI.dialogue("Error deleting file", "An error occurred while deleting the file", "Error", javafx.scene.control.Alert.AlertType.ERROR);
        }
    }

    @FXML
    public void logoutHandler() throws IOException {
        this.client.logout();
        clientUI.setScene("/Login.fxml", new LoginController(client));
    }

    @FXML
    public void switchViewHandler() throws IOException, InterruptedException, ExecutionException {
        if (switchView.equals("user files")) {
            switchView = "shared files";
            this.switchViewLabel.setText("Current view: " + this.switchView);
            displaySharedFiles();
        }
        else {
            switchView = "user files";
            this.switchViewLabel.setText("Current view: " + this.switchView);
            displayUserOwnedFiles();
        }

    }

    private void displaySharedFiles() throws InterruptedException, ExecutionException {

        this.displayFiles(this.client.getSharedFiles());
    }

    @SuppressWarnings("unchecked")
    public void shareFileHandler() throws IOException {
        if (currentlySelectedFile == null) {
            ClientUI.dialogue("No file selected", "Please select a file to share", "Error", javafx.scene.control.Alert.AlertType.ERROR);
            return;
        }

        // generate a dialog with a text field for the username and checkboxes for read
        // and write permissions
        Dialog shareDialog = clientUI.dialogWithTextField("Share File", "Enter the username of the user you want to share the file with");
        CheckBox readCheckBox = new CheckBox("Can Read");
        CheckBox writeCheckBox = new CheckBox("Can Write");
        HBox checkBoxes = new HBox();
        checkBoxes.setSpacing(10);
        checkBoxes.getChildren().addAll(readCheckBox, writeCheckBox);
        VBox vbox = new VBox();
        vbox.setSpacing(10);
        vbox.getChildren().addAll(shareDialog.getDialogPane().getContent(), checkBoxes);
        shareDialog.getDialogPane().setContent(vbox);

        // show the dialog and get the response
        shareDialog.showAndWait().ifPresent(response -> {
            if (response != null) {
                String username = response.toString();
                boolean canRead = readCheckBox.isSelected();
                boolean canWrite = writeCheckBox.isSelected();
                System.out.println(canRead);
                System.out.println(canWrite);

                // validate the username
                if (username.equals(client.username)) {
                    ClientUI.dialogue("Invalid username", "You cannot share a file with yourself", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                }

                else if (username.isEmpty()) {
                    ClientUI.dialogue("Invalid username", "Username cannot be empty", "Error", javafx.scene.control.Alert.AlertType.ERROR);
                }

                else {

                    // send the share request to the server
                    boolean res = this.client.shareFile(username, currentlySelectedFile.name, canWrite, canRead);

                    if (res)
                        ClientUI.dialogue("File shared", "The file has been shared with " + username, "Success", javafx.scene.control.Alert.AlertType.INFORMATION);
                    else
                        ClientUI.dialogue("Error sharing file", "An error occurred while sharing the file", "Error", javafx.scene.control.Alert.AlertType.ERROR);

                }
            }
        });

        // FXMLLoader loader = new
        // FXMLLoader(getClass().getResource("/ShareFile.fxml"));
        // ShareFileController controller = new ShareFileController(client,
        // currentlySelectedFile);
        // loader.setController(controller);
        // AnchorPane root = loader.load();
        // Scene scene = new Scene(root);
        // Stage stage = new Stage();
        // stage.setScene(scene);
        // stage.show();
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

                Label fileName = (this.switchView == "user files") ? new Label(file.name) : new Label(file.owner + "/" + file.name);
                fileName.setStyle("-fx-font-size: 10px;");
                fileName.setMaxWidth(40);
                fileName.setEllipsisString("...");
                fileName.setWrapText(true);
                fileName.setAlignment(javafx.geometry.Pos.CENTER);
                FileVBox fileVBox = new FileVBox(file, 5);

                fileVBox.setOnMouseClicked(event -> {
                    this.currentlySelectedFile = fileVBox.getFile();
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
        this.switchViewLabel.setText("Current view: " + this.switchView);
        this.setAdminControlsVisible(client.isAdmin);
        try {
            displayUserOwnedFiles();
        }
        catch (InterruptedException | ExecutionException e) {

        }

    }

}
