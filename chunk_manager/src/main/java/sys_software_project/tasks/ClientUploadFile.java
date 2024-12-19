package sys_software_project.tasks;

import java.util.HashMap;

import sys_software_project.PacketType;
import sys_software_project.SharedData;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.FileUploadRequest;

public class ClientUploadFile extends ClientTask {

    public SharedData response = new SharedData(false);
    private boolean alreadyRecievedResponse = false;

    public ClientUploadFile(Client client) {
        super(client);
    }

    @Override
    public void sendResponse(Object data) {
        HashMap<String, Object> hashMapData = (HashMap<String, Object>) data;
        if (hashMapData.containsKey("responseKind") && hashMapData.get("responseKind") == PacketType.ALLOCATE_SPACE) {
            SharedData data2 = (SharedData) hashMapData.get("data");
            this.response.set(data2.get());
            this.alreadyRecievedResponse = true;
            System.out.println("response:" + response.get());

        }

    }

    @Override
    public void doTask() throws InterruptedException {
        this.client.LoadBalancer.sendData(
                new Packet(new FileUploadRequest(this.client.ID, "/", 100, this.taskID), PacketType.UPLOAD_FILE));
        // //pause until response from file container is recieved if response hasnt
        // already been recieved
        if (!this.alreadyRecievedResponse)
            response.waitForUpdate();

    }

}
