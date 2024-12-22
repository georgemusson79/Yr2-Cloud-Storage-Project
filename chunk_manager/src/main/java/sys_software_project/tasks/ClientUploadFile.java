package sys_software_project.tasks;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

import sys_software_project.Chunk;
import sys_software_project.ChunkStream;
import sys_software_project.PacketType;
import sys_software_project.SharedData;
import sys_software_project.LoadBalancer.Client;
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

    }

    private boolean uploadFile(String fileName) throws IOException, ClassNotFoundException {
        ChunkStream chunkStream = new ChunkStream(2000, fileName);
        // while (!chunkStream.isEndOfFile()) {
        // Chunk c = chunkStream.getNextChunk();
        // c.writeChunk("");
        // }

        // Chunk.assembleFile("", "Screenshot (261).png0.chunk", "");
        return true;

    }

    @Override
    public void doTask() throws InterruptedException {
        this.client.LoadBalancer.sendData(new Packet(new FileUploadRequest(this.client.ID, "/", 100, this.taskID), PacketType.UPLOAD_FILE));
        this.setStatus(Status.WAITING);

        // //pause until response from file container is recieved if response hasnt
        // already been recieved
        this.completableFuture.thenAccept((res) -> {
            System.out.println(res);
            this.setStatus(Status.COMPLETE);
            try {
                this.uploadFile("C:/Users/george/Pictures/Screenshots/Screenshot (261).png");
            }
            catch (IOException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            catch (ClassNotFoundException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
        });

        // uploadFile("getName()")

    }

}
