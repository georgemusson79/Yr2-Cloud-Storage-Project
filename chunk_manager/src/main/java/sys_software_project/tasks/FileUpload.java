package sys_software_project.tasks;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

import sys_software_project.Chunk;
import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.Packet;

public class FileUpload extends Task {
    Chunk data;
    int userID;
    int numResponses = 0;
    FileMgrContainerConn[] fileConns;
    CompletableFuture<Object> awaitResponse = new CompletableFuture<>();
    HashMap<Integer, Boolean> responses = new HashMap<>();

    public FileUpload(int userID, Chunk data, FileMgrContainerConn[] fileConns) {
        this.userID = userID;
        this.fileConns = fileConns;
        this.data = data;

    }

    @Override
    public void doTask() {
        HashMap<String, Object> data = new HashMap<>();

        data.put("chunk", this.data);
        data.put("userID", this.userID);
        data.put("taskID", this.taskID);
        for (FileMgrContainerConn conn : fileConns) {
            conn.sendData(new Packet(data, PacketType.UPLOAD_FILE_CHUNK));
        }

        this.awaitResponse.thenAccept((res) -> {
            System.out.println("all responses recieved");
        });
    }

    @Override
    public synchronized void sendResponse(Object data) {
        HashMap<String, Object> response = (HashMap) data;
        this.responses.put((Integer) response.get("serverID"), (Boolean) response.get("response"));
        System.out.println("recieved response from server" + response.get("serverID") + " got response:" + response.get("response"));
        this.numResponses++;
        if (this.numResponses == this.fileConns.length) this.awaitResponse.complete("done");
    }
}
