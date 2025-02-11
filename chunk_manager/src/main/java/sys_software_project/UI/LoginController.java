package sys_software_project.UI;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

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

public class LoginController extends Controller {

    @FXML
    private Button registerBtn;

    @FXML
    private TextField userTextField;

    @FXML
    private PasswordField userPasswordField;

    public LoginController(Client c) {
        super(c);
    }

    public void clearFields() {
        userTextField.clear();
        userPasswordField.clear();
    }

    @FXML
    private void LoginBtnHandler(ActionEvent event) {
        String username = userTextField.getText();
        String password = userPasswordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            ClientUI.dialogue("Error", "Please fill in all fields", "Error", Alert.AlertType.ERROR);
        }
        else {
            boolean res = this.client.login(username, password);
            if (res) {
                try {
                    clientUI.setScene("/MainScreen.fxml", new MainScreenController(client));
                }
                catch (IOException e) {

                    e.printStackTrace();
                }
            }
            else {
                ClientUI.dialogue("Error", "Unable to login with provided credentials", "Error", Alert.AlertType.ERROR);
            }
        }
    }

    @FXML
    private void registerBtnHandler(ActionEvent event) {
        String username = userTextField.getText();
        String password = userPasswordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            ClientUI.dialogue("Error", "Please fill in all fields", "Error", Alert.AlertType.ERROR);
        }
        else {
            boolean res;
            try {
                res = this.client.register(username, password, false);
            }
            catch (InterruptedException | ExecutionException e) {
                res = false;
                e.printStackTrace();
            }
            if (res) {
                ClientUI.dialogue("Success", "You have been registered", "Success", Alert.AlertType.INFORMATION);

            }
            else {
                ClientUI.dialogue("Error", "Username already exists", "Error", Alert.AlertType.ERROR);
            }
            this.clearFields();

        }

    }

}
