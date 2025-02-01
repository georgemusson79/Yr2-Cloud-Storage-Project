package sys_software_project.UI;

import sys_software_project.LoadBalancer.Client;

public class ShareFileController extends Controller {

    private String currentlySelectedFile;

    public ShareFileController(Client client, String currentlySelectedFile) {
        super(client);
        this.currentlySelectedFile = currentlySelectedFile;
    }

}
