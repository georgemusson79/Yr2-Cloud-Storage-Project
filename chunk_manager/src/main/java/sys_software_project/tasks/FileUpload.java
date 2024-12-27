package sys_software_project.tasks;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.Chunk;
import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.ClientConn;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.LoadBalancer;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.Status;

public class FileUpload extends Task {
    Chunk data;
    int sessionID;
    int numResponses = 0;
    int clientTaskID;
    ClientConn client;
    FileMgrContainerConn[] fileConns;
    CompletableFuture<HashMap<String, Object>> awaitResponse = new CompletableFuture<>();
    HashMap<Integer, Boolean> responses = new HashMap<>();
    private String username;

    public FileUpload(String username, Chunk data, FileMgrContainerConn[] fileConns, ClientConn client, int clientTaskID) {
        this.username = username;
        this.fileConns = fileConns;
        this.data = data;
        this.client = client;
        this.clientTaskID = clientTaskID;
        this.username = client.username;
    }

    @Override
    public void doTask() {
        HashMap<String, Object> data = new HashMap<>();
        data.put("chunk", this.data);
        data.put("username", this.username);
        data.put("taskID", this.taskID);
        for (FileMgrContainerConn conn : fileConns) {
            conn.sendData(new Packet(data, PacketType.UPLOAD_FILE_CHUNK));
        }

        this.setStatus(Status.WAITING);
        HashMap<String, Object> response;
        try {
            response = this.awaitResponse.get();
            this.setStatus(Status.PROCESSING);
            this.responses.put((Integer) response.get("serverID"), (Boolean) response.get("response"));
            System.out.println("recieved response from file server " + response.get("serverID") + " got response:" + response.get("response"));
            this.numResponses++;
            if (this.numResponses == this.fileConns.length) {
                HashMap<String, Object> formattedData = new HashMap<>();
                formattedData.put("responses", this.responses);
                this.client.sendData(new Packet(new DataWithID(formattedData, clientTaskID), PacketType.TASK_RESPONSE));
                this.setStatus(Status.COMPLETE);
            }
        }
        catch (InterruptedException | ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }

    @Override
    public synchronized void sendResponse(Object data) {
        HashMap<String, Object> response = (HashMap) data;
        this.awaitResponse.complete(response);

    }
}
