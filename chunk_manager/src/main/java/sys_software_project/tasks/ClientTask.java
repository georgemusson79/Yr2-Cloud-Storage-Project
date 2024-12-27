package sys_software_project.tasks;

import sys_software_project.LoadBalancer.Client;

public abstract class ClientTask extends Task {
    protected Client client;

    public ClientTask(Client client) {
        super();
        this.client = client;
    }
}
