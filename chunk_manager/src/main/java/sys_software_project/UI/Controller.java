package sys_software_project.UI;

import java.net.URL;
import java.util.ResourceBundle;

import javafx.fxml.Initializable;
import sys_software_project.LoadBalancer.Client;

public class Controller implements Initializable {
    protected Client client;
    public ClientUI clientUI;

    Controller(Client client) {
        this.client = client;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
    }

}
