package sys_software_project.LoadBalancer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;

import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.PacketType;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private Socket socket;
    private LoadBalancerConn LoadBalancer;

    // TODO make ID persistent if the file container is shut down
    public int ID;

    // TODO assign these variables through a config file
    private long availableSpaceKB = 10000;
    private String storageDirectory = "C:/Users/george/Documents/comp sci/year2/sys softwarw labs/file_container_storage";

    private HashMap<String, Long> reservedMemorySpaces = new HashMap<>();

    public FileManagerContainer(String ip, int port) throws IOException {
        this.socket = new Socket(ip, port);
        Packet p = new Packet(ClientType.FILE_MANAGER, PacketType.IDENTIFY);
        this.LoadBalancer = new LoadBalancerConn(this.socket, this);
        this.LoadBalancer.sendData(p);
        System.out.println("connected");

        this.LoadBalancer.start();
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
        }

        this.LoadBalancer.sendData(new Packet(new DataWithID(success, taskID), PacketType.TASK_RESPONSE));

    }

    public void uploadFileChunk(Chunk chunk, String username, int taskID) throws IOException {
        String filedir = this.storageDirectory + "/" + username + "/";
        boolean res;
        try {
            res = chunk.writeChunk(filedir);
        }

        catch (Exception e) {
            System.out.println(e);
            res = false;
        }

        HashMap<String, Object> data = new HashMap<>();
        data.put("serverID", this.ID);
        data.put("response", res);
        this.LoadBalancer.sendData(new Packet(new DataWithID(data, taskID), PacketType.TASK_RESPONSE));

    }

}
