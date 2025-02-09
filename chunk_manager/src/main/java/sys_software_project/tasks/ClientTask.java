package sys_software_project.tasks;

import javafx.application.Platform;
import javafx.scene.control.Alert.AlertType;
import sys_software_project.GlobalLogger;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.UI.ClientUI;

public abstract class ClientTask extends Task {
    protected Client client;

    @Override
    public void sendFail(String msg) {
        if (client.ui != null) {
            Platform.runLater(() -> {
                ClientUI.dialogue("Error", msg, "Error", AlertType.ERROR);
            });
        }

        GlobalLogger.logger.severe(msg);
    }

    public ClientTask(Client client) {
        super();
        this.client = client;
    }
}
