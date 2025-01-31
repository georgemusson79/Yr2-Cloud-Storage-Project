package sys_software_project.tasks;

import java.io.IOException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import sys_software_project.Chunk;
import sys_software_project.ChunkStream;
import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.FileMgrContainerConn;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;

public class ClientUploadFile extends ClientTask {

    public boolean fileAllocationResponse = false;
    public boolean fileSpaceAllocated = false;
    public SecretKey secretKey = null;
    public int numContainerResponsesToWaitFor = 0;
    public int fileServerResponses = 0;
    ArrayList<FileMgrContainerConn> fileServers = new ArrayList<>();
    private CompletableFuture<Object> onComplete;
    private String filepath;

    public ClientUploadFile(Client client, CompletableFuture<Object> onComplete, String filepath) {
        super(client);
        this.onComplete = onComplete;
        this.filepath = filepath;
    }

    @Override
    public void sendResponse(Object data) {
        HashMap<String, Object> hashMapData = (HashMap<String, Object>) data;
        if (hashMapData.containsKey("responseKind") && hashMapData.get("responseKind") == PacketType.ALLOCATE_SPACE) {

            boolean data2 = (boolean) hashMapData.get("data");
            this.fileAllocationResponse = data2;
            this.fileSpaceAllocated = true;

            if (hashMapData.containsKey("serverResponsesCount")) this.numContainerResponsesToWaitFor = (int) hashMapData.get("serverResponsesCount");
            this.fileServerResponses++;
            System.out.println("space allocation response from file container");
            if (this.fileServerResponses == this.numContainerResponsesToWaitFor) this.response.complete(hashMapData);
        }

        else if (hashMapData.containsKey("responses")) {
            HashMap<Integer, Boolean> responses = (HashMap) hashMapData.get("responses");
            this.response.complete(responses);
        }

        if (hashMapData.containsKey("secretKey") && hashMapData.get("secretKey") != null) this.secretKey = (SecretKey) hashMapData.get("secretKey");

        System.out.println("completed response");

    }

    private boolean uploadFile(String fileName) throws IOException, ClassNotFoundException, InterruptedException, ExecutionException, NoSuchAlgorithmException, InvalidKeyException, NoSuchPaddingException, InvalidAlgorithmParameterException, IllegalBlockSizeException, BadPaddingException {
        ChunkStream chunkStream = new ChunkStream(2000, fileName);
        boolean success = true;

        while (!chunkStream.isEndOfFile()) {
            this.response = new CompletableFuture<>();
            Chunk c = chunkStream.getNextChunk();
            if (this.secretKey != null) c.encryptData(secretKey);
            this.client.LoadBalancer.sendData(new Packet(new DataWithID(c, taskID), PacketType.UPLOAD_FILE_CHUNK));
            HashMap<Integer, Boolean> responses = (HashMap) this.response.get();
            for (Integer key : responses.keySet()) if (responses.get(key) == false) success = false;
            if (success)
                System.out.println("chunk uploaded");
            else
                break;
            // Thread.sleep(3000);

        }

        if (success)
            System.out.println("done uploading");
        else
            System.out.println("Unable to complete upload");
        if (this.onComplete != null) this.onComplete.complete(true);

        this.setStatus(Status.COMPLETE);

        return true;

    }

    @Override
    public void doTask() {
        this.client.LoadBalancer.sendData(new Packet(new FileUploadRequest(this.client.username, "/", 100, this.taskID, this.secretKey), PacketType.UPLOAD_FILE));
        this.setStatus(Status.WAITING);

        // //pause until response from file container is recieved if response hasnt
        // already been recieved

        try {
            this.response.get();
            this.setStatus(Status.PROCESSING);
            System.out.println("space allocated");
        }
        catch (InterruptedException | ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        try {

            this.uploadFile(filepath);

        }
        catch (ClassNotFoundException | IOException | InterruptedException | ExecutionException | InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException | InvalidAlgorithmParameterException | IllegalBlockSizeException | BadPaddingException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

        // uploadFile("getName()")

    }

}
