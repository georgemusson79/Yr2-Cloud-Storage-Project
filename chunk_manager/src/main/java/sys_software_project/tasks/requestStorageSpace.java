package sys_software_project.tasks;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.ClientConn;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.LoadBalancer;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;

public class RequestStorageSpace extends Task {
    private FileMgrContainerConn fileContainer;
    private LoadBalancer lb;
    private long kb;
    private ClientConn client;
    int clientTaskID;

    // how many file servers the client should wait for before beginning upload
    // TODO: might change this later
    int numContainerResponsesToWaitFor;

    public RequestStorageSpace(FileUploadRequest request, FileMgrContainerConn fileContainer, ClientConn client, LoadBalancer lb, int numContainers) {
        this.fileContainer = fileContainer;
        this.kb = request.fileSz;
        this.client = client;
        clientTaskID = request.clientTaskID;
        this.lb = lb;
        this.numContainerResponsesToWaitFor = numContainers;
    }

    public void doTask() {
        HashMap<String, Object> dataToSend = new HashMap<>();
        dataToSend.put("taskID", this.taskID);
        dataToSend.put("username", this.client.username);
        dataToSend.put("kb", this.kb);

        fileContainer.sendData(new Packet(dataToSend, PacketType.ALLOCATE_SPACE));
        this.setStatus(Status.WAITING);
        boolean booleanResponse = false;
        try {
            booleanResponse = (boolean) this.response.get();
        }
        catch (InterruptedException | ExecutionException e) {
        }
        HashMap<String, Object> data = new HashMap<>();
        data.put("responseKind", PacketType.ALLOCATE_SPACE);
        data.put("data", booleanResponse);
        data.put("serverResponsesCount", this.numContainerResponsesToWaitFor);

        System.out.println("got response: " + booleanResponse);
        this.lb.allocateFileContainerToUser(this.client.username, fileContainer);
        this.client.sendData(new Packet(new DataWithID(data, taskID), PacketType.TASK_RESPONSE));

    }

    @Override
    // called by another thread causes the task to continue
    public void sendResponse(Object data) {

        this.response.complete((boolean) data);

    }
}
