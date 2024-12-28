package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.lang.reflect.Array;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.UnknownHostException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javax.crypto.SecretKey;

import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.PacketType;
import sys_software_project.SQL.DataType;
import sys_software_project.SQL.Database;
import sys_software_project.client.FileDownloadRequest;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;
import sys_software_project.tasks.AddUserToDB;
import sys_software_project.tasks.FileUpload;
import sys_software_project.tasks.RequestStorageSpace;
import sys_software_project.tasks.Task;
import sys_software_project.tasks.TryLogin;

public class LoadBalancer {

    private int endsessionIDCount = 0;
    private int fileMgrIDCount = 0;

    @SuppressWarnings("unused")
    public static void main(String[] args) throws IOException, ClassNotFoundException, SQLException {

        LoadBalancer s = new LoadBalancer(50);
    }

    private HashMap<String, FileMgrContainerConn[]> userAllowedFileConns = new HashMap<>();
    private final ServerSocket LoadBalancer;
    private TaskList tasks = new TaskList();
    public HashMap<String, FileMgrContainerConn> fileManagerContainers = new HashMap<>();
    public ArrayList<ClientConn> connections = new ArrayList<>();
    public boolean running = true;
    private String username = "cwk";
    private String password = "password";
    private String url = "jdbc:mysql://localhost:3306/FileServer";
    public Database db;

    private void _handleInitialConnection(Socket s) throws IOException, ClassNotFoundException {
        Connection c = new Connection(s);
        Packet p = c.recvPacket();
        if (p.getRequestType() == PacketType.IDENTIFY) {
            if (p.data == null) {
                System.out.println("Unable to connect to client because data was null");
            }
            else {
                HashMap<String, Object> data = (HashMap) p.data;
                ClientType type = (ClientType) data.get("kind");
                System.out.println(data);

                switch (type) {

                // identifies what kind of client has connected and assigns them an id number
                // and thread to listen to them on
                case ClientType.END_USER:
                    ClientConn clientConn = new ClientConn(c, this);
                    connections.add(clientConn);
                    clientConn.start();
                    clientConn.sendData(new Packet(this.endsessionIDCount, PacketType.ASSIGN_ID));
                    clientConn.sessionID = this.endsessionIDCount;
                    this.endsessionIDCount++;
                    break;

                case ClientType.FILE_MANAGER:
                    HashMap<String, Object> response = new HashMap<>();

                    boolean success = true;
                    int id = -1;
                    String name = (String) data.get("name");

                    if (this.fileManagerContainers.get(name) != null) success = false;

                    FileMgrContainerConn fileConn = new FileMgrContainerConn(c, this, name);

                    if (success) {
                        id = this.fileMgrIDCount;
                        this.fileMgrIDCount++;
                        fileManagerContainers.put(name, fileConn);
                        fileConn.start();
                    }

                    response.put("id", id);
                    response.put("success", success);
                    fileConn.sendData(new Packet(response, PacketType.ASSIGN_ID));

                    break;
                }
            }

        }

    }

    public void handleDownloadRequest(FileDownloadRequest freq, ClientConn client, int clientTaskID) {
        Task t = new Task() {

            CompletableFuture<Object> response = new CompletableFuture<>();

            @Override
            public void sendResponse(Object data) {
                if (data == null) {
                    System.out.println("Unable to continue");
                }

                response.complete(data);

            }

            public boolean sendFileChunks(HashMap<String, Object> fileInfo) {
                this.response = new CompletableFuture<>();
                String firstChunkPath = (String) fileInfo.get("pathToFirstChunk");
                SecretKey key = (SecretKey) fileInfo.get("secretKey");
                // send secretKey to client
                HashMap<String, Object> secretKeyHashMap = new HashMap<>();
                secretKeyHashMap.put("secretKey", key);
                secretKeyHashMap.put("lbTaskID", this.taskID);
                client.sendData(new Packet((new DataWithID(secretKeyHashMap, clientTaskID)), PacketType.TASK_RESPONSE));
                try {
                    boolean ready = (boolean) this.response.get();
                    response = new CompletableFuture<>();
                    if (ready) System.out.println("client recieved key");
                }
                catch (InterruptedException | ExecutionException e) {
                }

                // establish connection with file server and verify it contains the file chunk
                String[] splitPath = firstChunkPath.split("/", 2);
                String serverName = splitPath[0];
                String fileServerChunkPath = splitPath[1];
                FileMgrContainerConn fileServer;
                if (!fileManagerContainers.containsKey(serverName))
                    return false;
                else
                    fileServer = fileManagerContainers.get(serverName);

                // get first chunk from file server
                HashMap<String, Object> fileMgrData = new HashMap<>();
                fileMgrData.put("username", freq.username);
                fileMgrData.put("taskID", this.taskID);
                fileMgrData.put("serverFilePath", fileServerChunkPath);
                fileServer.sendData(new Packet(fileMgrData, PacketType.DOWNLOAD_FILE));

                try {
                    Chunk firstChunk = (Chunk) response.get();
                    HashMap<String, Object> data = new HashMap<>();
                    data.put("numChunks", firstChunk.totalChunks);
                    data.put("chunk", firstChunk);
                    data.put("loadBalancerTaskID", this.taskID);
                    response = new CompletableFuture<>();
                    client.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));
                    response.get();
                    if (firstChunk == null) return false;

                    String chunkActualFileName = firstChunk.fileName;
                    int numChunks = firstChunk.totalChunks;

                    // get the other chunks and send them to the client
                    for (int i = 1; i < numChunks; i++) {
                        response = new CompletableFuture<>();
                        int lastSlash = fileServerChunkPath.lastIndexOf("/");
                        String beforeFileName = fileServerChunkPath.substring(0, lastSlash);

                        String nextChunkPath = beforeFileName + "/" + chunkActualFileName + i + ".chunk";

                        fileMgrData = new HashMap<>();
                        fileMgrData.put("username", freq.username);
                        fileMgrData.put("taskID", this.taskID);
                        fileMgrData.put("serverFilePath", nextChunkPath);

                        fileServer.sendData(new Packet(fileMgrData, PacketType.DOWNLOAD_FILE));
                        Chunk chunk = (Chunk) this.response.get();
                        response = new CompletableFuture<>();
                        if (chunk == null) {
                            client.sendData(new Packet(new DataWithID(null, clientTaskID), PacketType.TASK_RESPONSE));
                            return false;
                        }

                        data = new HashMap<>();
                        data.put("numChunks", chunk.totalChunks);
                        data.put("chunk", chunk);
                        data.put("loadBalancerTaskID", this.taskID);

                        client.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));
                        response.get();
                        System.out.println("chunk sent successfully");

                    }
                }
                catch (InterruptedException | ExecutionException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }

                // send chunks to client
                return true;
            }

            @Override
            public void doTask() {
                HashMap<String, Object> fileInfo;
                try {
                    fileInfo = db.getFileChunk(freq.username, freq.userFilePath);
                }
                catch (SQLException e) {
                    fileInfo = null;
                }

                if (fileInfo == null || !this.sendFileChunks(fileInfo)) {
                    client.sendData(new Packet(new DataWithID(null, clientTaskID), PacketType.TASK_RESPONSE));
                }

            }

        };

        this.tasks.addTask(t);
    }

    public void tryLogin(String username, String password, int clientTaskID, ClientConn client) {
        this.tasks.addTask(new TryLogin(db, username, password, client, clientTaskID));
    }

    public void addUser(String username, String password, boolean isAdmin, ClientConn client, int clientTaskID) {
        this.tasks.addTask(new AddUserToDB(db, username, password, isAdmin, client, clientTaskID));
    }

    public boolean addUserFile(String serverFilePath, String clientDisplayFilePath, String username, SecretKey key) {
        try {
            return this.db.addFile(serverFilePath, clientDisplayFilePath, username, key);
        }
        catch (SQLException e) {
            return false;
        }
    }

    public void handleTaskResponse(DataWithID data) {
        this.tasks.sendResponse(data);
    }

    public synchronized void allocateFileContainerToUser(String username, FileMgrContainerConn fc) {
        FileMgrContainerConn[] containers = { fc };
        if (!this.userAllowedFileConns.containsKey(username)) {
            this.userAllowedFileConns.put(username, containers);
        }

        else {
            containers = new FileMgrContainerConn[this.userAllowedFileConns.get(username).length + 1];
            System.arraycopy(this.userAllowedFileConns.get(username), 0, containers, 0, this.userAllowedFileConns.get(username).length);
            containers[containers.length - 1] = fc;
        }
    }

    public void handleFileUploadRequest(FileUploadRequest req, ClientConn client) {

        // TODO handle file upload request from user
        // TODO make work for multiple containers
        // TODO error handling if no continer
        Task t = new RequestStorageSpace(req, this.fileManagerContainers.get("temp"), client, this);
        this.tasks.addTask(t);
        // t.begin(false);

    }

    public void handleFileChunkUpload(Chunk chunk, ClientConn client, int clientTaskID) throws Exception {
        FileMgrContainerConn[] fileConns = this.userAllowedFileConns.get(client.username);
        // TODO handle if no fileconns allowed
        if (fileConns == null) {
            System.err.println("no file containers allocated, unable to continue");
            client.sendData(new Packet(new DataWithID(Status.FAILED, clientTaskID), PacketType.TASK_RESPONSE));
            return;
        }
        FileUpload t = new FileUpload(client.username, chunk, fileConns, client, clientTaskID);
        this.tasks.addTask(t);
    }

    // private boolean RequestStorageSpace(FileMgrContainerConn container,long kb) {
    // this.tasks.addTask(new );
    // }

    LoadBalancer(int port) throws UnknownHostException, IOException, ClassNotFoundException, SQLException {
        LoadBalancer = new ServerSocket(port);
        System.out.println("LoadBalancer started");

        this.db = new Database(url, username, password, true);
        this.db.addUser("tmp", "tmp", true);

        while (running) {
            Socket s = LoadBalancer.accept();
            this._handleInitialConnection(s);

            for (Connection conn : this.connections) {
                if (!conn.running) {
                    this.connections.remove(conn);
                }
            }

            System.out.println(s.getRemoteSocketAddress().toString() + " connected");
        }

    }

}
