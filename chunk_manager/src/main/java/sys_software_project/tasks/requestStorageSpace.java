package sys_software_project.tasks;

import java.util.HashMap;

import sys_software_project.PacketType;
import sys_software_project.SharedData;
import sys_software_project.LoadBalancer.ClientConn;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;

public class RequestStorageSpace extends Task {
    private FileMgrContainerConn fileContainer;
    private long kb;
    public SharedData response = new SharedData(false);
    private boolean alreadyRecievedResponse = false;
    private ClientConn client;
    int clientTaskID;

    public RequestStorageSpace(FileUploadRequest request, FileMgrContainerConn fileContainer, ClientConn client) {
        this.fileContainer = fileContainer;
        this.kb = request.fileSz;
        this.client = client;
        clientTaskID = request.clientTaskID;
    }

    public void doTask() {
        fileContainer.sendData(new Packet(new DataWithID(this.kb, this.taskID), PacketType.ALLOCATE_SPACE));

        try {
            // //pause until response from file container is recieved if response hasnt
            // already been recieved
            if (!this.alreadyRecievedResponse)
                response.waitForUpdate();

            System.out.println("got response: " + this.response.get());
            HashMap<String, Object> data = new HashMap<>();
            data.put("responseKind", PacketType.ALLOCATE_SPACE);
            data.put("data", response);
            this.client.sendData(new Packet(new DataWithID(data, taskID), PacketType.TASK_RESPONSE));
            this.setStatus(Status.COMPLETE);

        } catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }

    @Override
    public void sendResponse(Object data) {

        System.out.printf("here\n");
        this.response.set(data);
        this.alreadyRecievedResponse = true;

    }
}
