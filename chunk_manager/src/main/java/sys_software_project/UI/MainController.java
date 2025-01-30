package sys_software_project.UI;

import java.util.Optional;

import org.sqlite.core.DB;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Group;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import sys_software_project.LoadBalancer.Client;

public class MainController {

    @FXML
    private Button registerBtn;

    @FXML
    private TextField userTextField;

    @FXML
    private PasswordField userPasswordField;

    private Client c;

    public static void main(String[] args) {
        App.main(args);


    }
  
    public MainController(Client c) {
        this.c=c;
    }

    @FXML
    private void registerBtnHandler(ActionEvent event) {
        String username = userTextField.getText();
        String password = userPasswordField.getText();
        System.out.println(username + " " + password);

    }

    private void dialogue(String headerMsg, String contentMsg) {
        Stage secondaryStage = new Stage();
        Group root = new Group();
        Scene scene = new Scene(root, 300, 300, Color.DARKGRAY);

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Confirmation Dialog");
        alert.setHeaderText(headerMsg);
        alert.setContentText(contentMsg);

    }
}
