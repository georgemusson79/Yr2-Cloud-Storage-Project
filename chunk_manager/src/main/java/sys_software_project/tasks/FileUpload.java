package sys_software_project.tasks;

import java.util.logging.Level;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.Chunk;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.ClientConn;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.LoadBalancer;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.Status;

public class FileUpload extends Task {
    Chunk data;
    int numResponses = 0;
    int clientTaskID;
    ClientConn client;
    FileMgrContainerConn[] fileConns;
    int minRequiredResponses;

    HashMap<Integer, Boolean> responses = new HashMap<>();
    private String username;

    public FileUpload(String username, Chunk data, FileMgrContainerConn[] fileConns, ClientConn client, int clientTaskID, int minRequiredResponses) {
        this.username = username;
        this.fileConns = fileConns;
        this.data = data;
        this.client = client;
        this.clientTaskID = clientTaskID;
        this.username = client.username;
        this.minRequiredResponses = minRequiredResponses;
    }

    @Override
    public void doTask() {
        HashMap<String, Object> data = new HashMap<>();
        data.put("chunk", this.data);
        data.put("username", this.username);
        data.put("taskID", this.taskID);

        ArrayList<FileMgrContainerConn> workingContainers = new ArrayList<>();
        for (FileMgrContainerConn conn : fileConns) {
            boolean uploadSuccess = conn.sendData(new Packet(data, PacketType.UPLOAD_FILE_CHUNK));
            if (uploadSuccess) workingContainers.add(conn);

        }

        if (workingContainers.size() != this.minRequiredResponses) {
            this.client.sendData(new Packet(new DataWithID("Unable to connect to file servers", this.clientTaskID), PacketType.TASK_FAILED));
        }

        this.setStatus(Status.WAITING);
        HashMap<String, Object> hashResponse;
        try {
            for (FileMgrContainerConn workingServer : workingContainers) {
                hashResponse = (HashMap<String, Object>) this.response.get();
                this.setStatus(Status.PROCESSING);
                this.responses.put((Integer) hashResponse.get("serverID"), (Boolean) hashResponse.get("response"));
                GlobalLogger.logger.log(java.util.logging.Level.INFO, "response received from the file server " + hashResponse.get("serverID") + " with response " + hashResponse.get("response"));
                this.numResponses++;
                if (this.numResponses == workingContainers.size()) {
                    HashMap<String, Object> formattedData = new HashMap<>();
                    formattedData.put("responses", this.responses);
                    this.client.sendData(new Packet(new DataWithID(formattedData, clientTaskID), PacketType.TASK_RESPONSE));
                }
            }

        }
        catch (InterruptedException | ExecutionException e) {
            this.client.sendData(new Packet(new DataWithID("Unable to connect to file servers", this.clientTaskID), PacketType.TASK_FAILED));
        }

    }

    @Override
    public synchronized void sendResponse(Object data) {
        HashMap<String, Object> hashResponse = (HashMap) data;
        this.response.complete(hashResponse);

    }
}
