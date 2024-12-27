package sys_software_project.tasks;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.PacketType;
import sys_software_project.SharedData;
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
    private CompletableFuture<Boolean> completableFuture = new CompletableFuture<>();
    private ClientConn client;
    int clientTaskID;

    public RequestStorageSpace(FileUploadRequest request, FileMgrContainerConn fileContainer, ClientConn client, LoadBalancer lb) {
        this.fileContainer = fileContainer;
        this.kb = request.fileSz;
        this.client = client;
        clientTaskID = request.clientTaskID;
        this.lb = lb;
    }

    public void doTask() {
        HashMap<String, Object> dataToSend = new HashMap<>();
        dataToSend.put("taskID", this.taskID);
        dataToSend.put("username", this.client.username);
        dataToSend.put("kb", this.kb);

        fileContainer.sendData(new Packet(dataToSend, PacketType.ALLOCATE_SPACE));
        this.setStatus(Status.WAITING);
        boolean response = false;
        try {
            response = this.completableFuture.get();
        }
        catch (InterruptedException | ExecutionException e) {
        }
        HashMap<String, Object> data = new HashMap<>();
        data.put("responseKind", PacketType.ALLOCATE_SPACE);
        data.put("data", response);
        System.out.println("got response: " + response);
        this.lb.allocateFileContainerToUser(this.client.username, fileContainer);
        this.client.sendData(new Packet(new DataWithID(data, taskID), PacketType.TASK_RESPONSE));

    }

    @Override
    // called by another thread causes the task to continue
    public void sendResponse(Object data) {

        System.out.printf("here\n");
        this.completableFuture.complete((boolean) data);

    }
}
