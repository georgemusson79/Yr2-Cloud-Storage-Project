package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;
import java.util.logging.Logger;

import javax.crypto.SecretKey;

import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.PacketType;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private static final Logger logger = Logger.getLogger(FileManagerContainer.class.getName());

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
        logger.info("container name:" + name);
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

    public void downloadFileChunk(String username, String filepath, int taskID) {
        try {
            logger.info("Downloading file chunk: " + filepath);
            Chunk c = Chunk.getFileAsChunk(filepath);
            logger.info("Found file chunk " + c.index + " for " + c.fileName);

            LoadBalancer.sendData(new Packet(new DataWithID(c, taskID), PacketType.TASK_RESPONSE));
        }
        catch (IOException | ClassNotFoundException e) {
            logger.severe("Unable to find file " + filepath);
            LoadBalancer.sendData(new Packet(new DataWithID(null, taskID), PacketType.TASK_RESPONSE));
        }

    }

    // secret key only needs to be sent on first file chunk upload
    public void uploadFileChunk(Chunk chunk, String username) throws IOException {

        String filedir = this.storageDirectory + "/" + username + "/";
        try {
            if (chunk.index == 0) {
                HashMap<String, Object> data = new HashMap<>();
                data.put("serverFilePath", this.containerName + "/" + filedir + chunk.fileName + "0.chunk");
                data.put("userDisplayPath", chunk.fileName);
                data.put("username", username);
                data.put("secretKey", chunk.key);
                data.put("fileSize", chunk.data.length * chunk.totalChunks);
                this.LoadBalancer.sendData(new Packet(data, PacketType.SQL_ADD_USER_FILE));
            }

            logger.info("Uploading chunk for " + chunk.fileName);
            chunk.key = null;
            chunk.writeChunk(filedir);

            if (chunk.index == chunk.totalChunks - 1) {
                logger.info(chunk.fileName + " fully uploaded");
                this.LoadBalancer.sendData(new Packet(username, PacketType.CLIENT_UPDATE_FILES));
            }

        }

        catch (Exception e) {
            logger.severe("Error during file upload: " + e.getMessage());
            e.printStackTrace();
        }

    }

}
