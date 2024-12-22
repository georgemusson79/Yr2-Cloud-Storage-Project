package sys_software_project.tasks;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.Chunk;
import sys_software_project.ChunkStream;
import sys_software_project.PacketType;
import sys_software_project.SharedData;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;

public class ClientUploadFile extends ClientTask {

    public CompletableFuture<Object> completableFuture = new CompletableFuture<>();
    public boolean fileAllocationResponse = false;
    public boolean fileSpaceAllocated = false;

    public ClientUploadFile(Client client) {
        super(client);
    }

    @Override
    public void sendResponse(Object data) {
        HashMap<String, Object> hashMapData = (HashMap<String, Object>) data;
        if (hashMapData.containsKey("responseKind") && hashMapData.get("responseKind") == PacketType.ALLOCATE_SPACE && !this.fileSpaceAllocated) {

            boolean data2 = (boolean) hashMapData.get("data");
            this.fileAllocationResponse = data2;
            this.fileSpaceAllocated = true;
            this.completableFuture.complete(hashMapData);

        }

        else if (hashMapData.containsKey("responses")) {
            HashMap<Integer, Boolean> responses = (HashMap) hashMapData.get("responses");
            this.completableFuture.complete(responses);
        }

        System.out.println("completed response");

    }

    private boolean uploadFile(String fileName) throws IOException, ClassNotFoundException, InterruptedException, ExecutionException {
        ChunkStream chunkStream = new ChunkStream(2000, fileName);
        boolean success = true;

        while (!chunkStream.isEndOfFile()) {
            this.completableFuture = new CompletableFuture<>();
            Chunk c = chunkStream.getNextChunk();
            this.client.LoadBalancer.sendData(new Packet(new DataWithID(c, taskID), PacketType.UPLOAD_FILE_CHUNK));
            HashMap<Integer, Boolean> responses = (HashMap) this.completableFuture.get();
            for (Integer key : responses.keySet()) if (responses.get(key) == false) success = false;
            if (success)
                System.out.println("chunk uploaded");
            else
                break;

        }

        if (success)
            System.out.println("done uploading");
        else
            System.out.println("upload failed");

        this.setStatus(Status.COMPLETE);

        return true;

    }

    @Override
    public void doTask() {
        this.client.LoadBalancer.sendData(new Packet(new FileUploadRequest(this.client.ID, "/", 100, this.taskID), PacketType.UPLOAD_FILE));
        this.setStatus(Status.WAITING);

        // //pause until response from file container is recieved if response hasnt
        // already been recieved
        try {
            this.completableFuture.get();
        }
        catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        try {
            this.completableFuture = new CompletableFuture<>();
            this.uploadFile("C:\\Users\\george\\Pictures\\Screenshots\\Screenshot (11).png");
            this.completableFuture.get();
        }
        catch (ClassNotFoundException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        catch (ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        // uploadFile("getName()")

    }

}
