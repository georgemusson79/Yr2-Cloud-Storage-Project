package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;
import java.util.Scanner;

import javax.crypto.SecretKey;

import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.PacketType;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private Socket socket;
    private LoadBalancerConn LoadBalancer;
    public String containerName = "temp";

    // TODO make ID persistent if the file container is shut down
    public int ID;

    // TODO assign these variables through a config file
    private long availableSpaceKB = 10000;
    private String storageDirectory = "C:/Users/george/Documents/comp sci/year2/sys softwarw labs/file_container_storage";

    private HashMap<String, Long> reservedMemorySpaces = new HashMap<>();

    


    public FileManagerContainer(String ip, int port, String name) throws IOException {
        this.storageDirectory += "/" + name;
        System.out.println("container name:" + name);
        this.containerName = name;
        this.socket = new Socket(ip, port);
        HashMap<String, Object> data = new HashMap<>();
        data.put("kind", ClientType.FILE_MANAGER);
        data.put("name", this.containerName);
        Packet p = new Packet(data, PacketType.IDENTIFY);
        this.LoadBalancer = new LoadBalancerConn(this.socket, this);
        this.LoadBalancer.start();
        this.LoadBalancer.sendData(p);
    }

    public FileManagerContainer(String ip, int port) throws IOException {
        this.socket = new Socket(ip, port);
        HashMap<String, Object> data = new HashMap<>();
        data.put("kind", ClientType.FILE_MANAGER);
        data.put("name", this.containerName);
        Packet p = new Packet(data, PacketType.IDENTIFY);
        this.LoadBalancer = new LoadBalancerConn(this.socket, this);
        this.LoadBalancer.start();
        this.LoadBalancer.sendData(p);
        boolean running = true;
        while (running) {

        }
    }

    @Override
    public ClientType getClientType() {
        return ClientType.FILE_MANAGER;
    }

    public void allocateSpace(long kb, int taskID, String username) {
        boolean success = false;
        if (this.availableSpaceKB - kb >= 0) {
            success = true;
            this.availableSpaceKB -= kb;
            this.reservedMemorySpaces.put(username, kb);
            System.out.println("space of " + kb + " allocated for " + username);
        }

        this.LoadBalancer.sendData(new Packet(new DataWithID(success, taskID), PacketType.TASK_RESPONSE));

    }

    public void downloadFileChunk(String username, String filepath, int taskID) {
        try {
            Chunk c = Chunk.getFileAsChunk(filepath);
            System.out.println("found file chunk " + c.index + "for " + c.fileName);

            LoadBalancer.sendData(new Packet(new DataWithID(c, taskID), PacketType.TASK_RESPONSE));
        }
        catch (IOException | ClassNotFoundException e) {
            System.out.println("Unable to find file " + filepath);
            LoadBalancer.sendData(new Packet(new DataWithID(null, taskID), PacketType.TASK_RESPONSE));
        }

    }

    // secret key only needs to be sent on first file chunk upload
    public void uploadFileChunk(Chunk chunk, String username, int taskID) throws IOException {

        // TODO: make it so that the user can make their own directories
        String filedir = this.storageDirectory + "/" + username + "/";
        boolean res;
        SecretKey key = null;
        try {
            if (chunk.index == 0) {
                key = Chunk.genSecretKey();
                chunk.encryptData(key);
                HashMap<String, Object> data = new HashMap<>();
                data.put("serverFilePath", this.containerName + "/" + filedir + chunk.fileName + "0.chunk");
                data.put("userDisplayPath", chunk.fileName);
                data.put("username", username);
                data.put("secretKey", key);
                data.put("fileSize", this.reservedMemorySpaces.get(username));
                this.LoadBalancer.sendData(new Packet(data, PacketType.SQL_ADD_USER_FILE));
            }

            System.out.println("uploaded chunk for " + chunk.fileName);

            if (chunk.index == chunk.totalChunks - 1) {
                this.reservedMemorySpaces.remove(username);
            }

            res = chunk.writeChunk(filedir);

        }

        catch (Exception e) {
            System.out.println(e);
            res = false;
        }

        HashMap<String, Object> data = new HashMap<>();
        data.put("serverID", this.ID);
        data.put("response", res);
        data.put("secretKey", key);
        this.LoadBalancer.sendData(new Packet(new DataWithID(data, taskID), PacketType.TASK_RESPONSE));

    }

}
