package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.UnknownHostException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;

import javax.crypto.SecretKey;
import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.SQL.Database;
import sys_software_project.client.FileDownloadRequest;
import sys_software_project.client.UserFile;
import sys_software_project.tasks.AddUserToDB;
import sys_software_project.tasks.Task;
import sys_software_project.tasks.TryLogin;

public class LoadBalancer {

    private int endsessionIDCount = 0;
    private int fileMgrIDCount = 0;
    private int numFileContainersToUpload = 4;

    private TrafficLoad trafficLoad = TrafficLoad.LOW;
    private SchedulingMethod schedulingType = SchedulingMethod.ROUND_ROBIN;

    private int roundRobinIndex = 0;

    @SuppressWarnings("unused")
    public static void main(String[] args) throws IOException, ClassNotFoundException, SQLException {
        Class.forName("com.mysql.jdbc.Driver");
        int port = 50;
        String ip = "localhost";
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
            case "-port":
                if (i + 1 < args.length) {
                    port = Integer.parseInt(args[++i]);
                }
                break;
            case "-ip":
                if (i + 1 < args.length) {
                    ip = args[++i];
                }
                break;
            }
        }
        LoadBalancer s = new LoadBalancer(ip, port);
    }

    private HashMap<String, FileMgrContainerConn[]> userAllowedFileConns = new HashMap<>();
    private final ServerSocket LoadBalancer;
    private TaskList tasks = new TaskList(this);

    public HashMap<UserFile, Lock> fileLocks = new HashMap<>() {
        @Override
        public boolean containsKey(Object key) {
            if (key instanceof UserFile) {
                UserFile userFileKey = (UserFile) key;
                for (UserFile userFile : this.keySet()) {
                    if (userFile.owner.equals(userFileKey.owner) && userFile.name.equals(userFileKey.name)) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public Lock get(Object key) {
            if (key instanceof UserFile) {
                UserFile userFileKey = (UserFile) key;
                for (UserFile userFile : this.keySet()) {
                    if (userFile.name.equals(userFileKey.name) && userFile.name.equals(userFileKey.name)) {
                        return super.get(userFile);
                    }
                }
            }
            return null;
        }
    };

    public Object fileManagerContainerLock = new Object();
    // name of file manager container with socket to file container
    public HashMap<String, FileMgrContainerConn> fileManagerContainers = new HashMap<>();
    public ArrayList<ClientConn> connections = new ArrayList<>();
    public boolean running = true;
    private String username = "cwk";
    private String password = "password";
    private String url = "jdbc:mysql://localhost:3306/fileserver";
    public Database db;

    public void syncDatabaseWithFileContainers() {
        Task t = new Task() {

            HashSet<FileHeader> allFiles = new HashSet<>();

            @Override
            public void doTask() {
                // fetch all files from all servers
                for (FileMgrContainerConn fileServer : fileManagerContainers.values()) {
                    fileServer.sendData(new Packet(this.taskID, PacketType.REQUEST_FILENAMES));
                    FileHeader[] files = (FileHeader[]) this.awaitResponse();
                    if (files != null) {
                        for (FileHeader file : files) {
                            if (!allFiles.contains(file)) allFiles.add(file);
                        }
                    }
                }

                // sync db
                db.sync(allFiles);

            }

            @Override
            public void sendResponse(Object data) {
                this.completeResponse(data);
            }
        };

        this.tasks.addTask(t);
    }

    public int getNumFileContainersToUpload() {
        if (this.fileManagerContainers.size() < this.numFileContainersToUpload)
            return this.fileManagerContainers.size();
        else
            return this.numFileContainersToUpload;
    }

    public void setTrafficLoad(TrafficLoad trafficLoad) {
        this.trafficLoad = trafficLoad;
        for (FileMgrContainerConn fileServer : this.fileManagerContainers.values()) {
            fileServer.sendData(new Packet(trafficLoad, PacketType.SET_TRAFFIC_LOAD));
        }
    }

    public void deleteFile(String owner, String filename, int taskID, ClientConn client) {
        Task t = new Task() {

            @Override
            public void doTask() {

                boolean canWrite = db.canWrite(owner, filename, client.username);
                // if user is not admin or doesnt have permissions do not let them access the
                // file
                if (!canWrite && !db.userIsAdmin(client.username)) {
                    client.sendTaskFail("User does not have permission to delete file", taskID);
                    return;
                }

                int successCount = 0;
                String[] fileInstances = db.getFileServerName(owner, filename);
                for (String fileInstance : fileInstances) {
                    FileMgrContainerConn fileServer = fileManagerContainers.get(fileInstance);
                    if (fileServer == null) {
                        client.sendTaskFail("File server not found", taskID);
                        db.deleteUserOwnedFile(owner, filename);
                        return;
                    }
                    HashMap<String, Object> data = new HashMap<>();
                    data.put("owner", owner);
                    data.put("filename", filename);
                    if (!fileServer.sendData(new Packet(new DataWithID(data, taskID), PacketType.DELETE_FILE))) {
                        client.sendTaskFail("Unable to connect to the file server", taskID);
                        return;
                    }
                    boolean success = (boolean) this.awaitResponse();

                    if (!success) {
                        client.sendData(new Packet(new DataWithID("Unable to delete file", taskID), PacketType.TASK_FAILED));
                        return;
                    }

                }

                if (db.deleteUserOwnedFile(owner, filename))
                    client.sendData(new Packet(new DataWithID("", taskID), PacketType.TASK_RESPONSE));
                else
                    client.sendData(new Packet(new DataWithID("Unable to delete file", taskID), PacketType.TASK_FAILED));

            }

            @Override
            public void sendResponse(Object data) {
                this.response.complete(data);
            }

        };

        this.tasks.addTask(t);

    }

    private void _handleInitialConnection(Socket s) throws IOException, ClassNotFoundException {
        Connection c = new Connection(s);
        Packet p = c.recvPacket();
        if (p.getRequestType() == PacketType.IDENTIFY) {
            if (p.data == null) {
                GlobalLogger.logger.log(Level.WARNING, "Unable to connect to client because data was null");
            }
            else {
                HashMap<String, Object> data = (HashMap) p.data;
                ClientType type = (ClientType) data.get("kind");
                GlobalLogger.logger.log(Level.INFO, data.toString());

                switch (type) {

                // identifies what kind of client has connected and assigns them an id number
                // and thread to listen to them on
                case END_USER:
                    ClientConn clientConn = new ClientConn(c, this);
                    connections.add(clientConn);
                    clientConn.start();
                    clientConn.sendData(new Packet(this.endsessionIDCount, PacketType.ASSIGN_ID));
                    clientConn.sessionID = this.endsessionIDCount;
                    this.endsessionIDCount++;
                    break;

                case FILE_MANAGER:
                    HashMap<String, Object> response = new HashMap<>();
                    response.put("baseTrafficLoad", this.trafficLoad);

                    boolean success = true;
                    int id = -1;
                    String name = (String) data.get("name");
                    synchronized (this.fileManagerContainerLock) {
                        if (this.fileManagerContainers.get(name) != null) success = false;
                    }

                    FileMgrContainerConn fileConn = new FileMgrContainerConn(c, this, name);

                    if (success) {
                        id = this.fileMgrIDCount;
                        this.fileMgrIDCount++;
                        synchronized (this.fileManagerContainerLock) {
                            fileManagerContainers.put(name, fileConn);
                            fileConn.start();

                        }
                    }

                    response.put("id", id);
                    response.put("success", success);
                    fileConn.sendData(new Packet(response, PacketType.ASSIGN_ID));
                    this.syncDatabaseWithFileContainers();

                    break;
                }
            }

        }

    }

    // lock file and add it to local list of locked files
    public void lockFile(UserFile file) {
        Lock fileLock;
        if (!fileLocks.containsKey(file)) {
            fileLock = new ReentrantLock();
            fileLocks.put(file, fileLock);
        }
        else {
            fileLock = fileLocks.get(file);
        }
        fileLock.lock();
    }

    // unlock the file and delete it from the list of locked files
    public void unlockFile(UserFile file) {
        if (!fileLocks.containsKey(file)) return;
        Lock fileLock = fileLocks.get(file);
        fileLock.unlock();
        fileLocks.remove(file);
    }

    // generate a random time in ms to add to the task completion time depending on
    // simulated
    // traffic load
    public int getRandomWaitTime() {
        Random rand = new Random();
        int randomExtraTime = rand.nextInt(0, 20000);
        int trafficCoefficient = 0;
        switch (this.trafficLoad) {
        case LOW:
            break;
        case MEDIUM:
            trafficCoefficient = 1;
            break;
        case HIGH:
            trafficCoefficient = 2;
            break;
        }
        randomExtraTime *= trafficCoefficient;
        return randomExtraTime;
    }

    public boolean verifyFileExists(String owner, String path) throws SQLException {
        return this.db.fileExists(owner, path);
    }

    public void handleDownloadRequest(FileDownloadRequest freq, ClientConn client, int clientTaskID) {
        Task t = new Task() {

            @Override
            public void sendResponse(Object data) {
                if (data == null) {
                    GlobalLogger.logger.log(Level.WARNING, "Unable to continue");
                }

                response.complete(data);

            }

            public boolean sendFileChunks(HashMap<String, Object> fileInfo) {
                this.response = new CompletableFuture<>();
                ArrayList<String> firstChunkPaths = (ArrayList<String>) fileInfo.get("pathsToFirstChunk");
                HashMap<String, String> serverAndFilePath = new HashMap<>();
                SecretKey key = (SecretKey) fileInfo.get("secretKey");
                // send secretKey to client
                HashMap<String, Object> secretKeyHashMap = new HashMap<>();
                secretKeyHashMap.put("secretKey", key);
                secretKeyHashMap.put("lbTaskID", this.taskID);
                client.sendData(new Packet((new DataWithID(secretKeyHashMap, clientTaskID)), PacketType.TASK_RESPONSE));

                try {
                    boolean ready = (boolean) this.response.get();
                    response = new CompletableFuture<>();
                    if (ready) GlobalLogger.logger.log(Level.INFO, "client received key");
                }
                catch (InterruptedException | ExecutionException e) {
                }

                // establish connection with file servers and verify it contains the file chunk
                String fileServerChunkPath = null;

                for (String path : firstChunkPaths) {
                    String[] split = path.split("/", 2);
                    String serverName = split[0];
                    fileServerChunkPath = split[1];
                    serverAndFilePath.put(serverName, fileServerChunkPath);

                }

                if (serverAndFilePath.isEmpty()) return false;

                FileMgrContainerConn fileServer = null;

                ArrayList<String> invalidServers = new ArrayList<>();

                // remove servers that dont exist in the load balancer
                synchronized (fileManagerContainerLock) {
                    for (String serverName : serverAndFilePath.keySet()) {
                        if (!fileManagerContainers.containsKey(serverName))
                            invalidServers.add(serverName);
                        else
                            fileServer = fileManagerContainers.get(serverName);
                        break;
                    }

                    for (String invalidServer : invalidServers) {
                        serverAndFilePath.remove(invalidServer);
                    }

                    // fail if no file servers are available
                    if (fileServer == null) return false;
                }

                try {

                    // get first chunk from file server

                    HashMap<String, Object> fileMgrData = new HashMap<>();
                    fileMgrData.put("username", freq.username);
                    fileMgrData.put("taskID", this.taskID);
                    fileMgrData.put("serverFilePath", fileServerChunkPath);

                    fileServer.sendData(new Packet(fileMgrData, PacketType.DOWNLOAD_FILE));

                    Chunk firstChunk = (Chunk) response.get();
                    if (firstChunk == null) return false;

                    HashMap<String, Object> data = new HashMap<>();
                    data.put("numChunks", firstChunk.totalChunks);
                    data.put("chunk", firstChunk);
                    data.put("loadBalancerTaskID", this.taskID);
                    response = new CompletableFuture<>();
                    client.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));

                    response.get();

                    String chunkActualFileName = firstChunk.fileName;
                    int numChunks = firstChunk.totalChunks;

                    // get the other chunks and send them to the client
                    for (int i = 1; i < numChunks; i++) {
                        boolean chunkSent = false;
                        for (String serverName : serverAndFilePath.keySet()) {
                            fileServerChunkPath = serverAndFilePath.get(serverName);
                            response = new CompletableFuture<>();
                            int lastSlash = fileServerChunkPath.lastIndexOf("/");
                            String beforeFileName = fileServerChunkPath.substring(0, lastSlash);

                            String nextChunkPath = beforeFileName + "/" + chunkActualFileName + i + ".chunk";

                            fileMgrData = new HashMap<>();
                            fileMgrData.put("username", freq.username);
                            fileMgrData.put("taskID", this.taskID);
                            fileMgrData.put("serverFilePath", nextChunkPath);

                            fileServer = fileManagerContainers.get(serverName);
                            if (fileServer != null) {
                                // CompletableFuture<FileContainerStatus> awaitServerStatus = new
                                // CompletableFuture<>();
                                // // getFileContainerStatus(fileServer, awaitServerStatus);
                                // FileContainerStatus status = awaitServerStatus.get();
                                // if (status == null || !fileServer.sendData(new Packet(fileMgrData,
                                // PacketType.DOWNLOAD_FILE))) continue;

                                if (!fileServer.sendData(new Packet(fileMgrData, PacketType.DOWNLOAD_FILE))) continue;

                                Chunk chunk = (Chunk) this.response.get();
                                response = new CompletableFuture<>();
                                if (chunk != null) {
                                    data = new HashMap<>();
                                    data.put("numChunks", chunk.totalChunks);
                                    data.put("chunk", chunk);
                                    data.put("loadBalancerTaskID", this.taskID);

                                    client.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));
                                    response.get();
                                    GlobalLogger.logger.log(Level.INFO, "chunk sent successfully");
                                    chunkSent = true;
                                    break;
                                }
                            }
                        }

                        if (!chunkSent) {
                            client.sendData(new Packet(new DataWithID(null, clientTaskID), PacketType.TASK_RESPONSE));
                            return false;
                        }
                    }
                }
                catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                    return false;
                }

                // send chunks to client
                return true;
            }

            @Override
            public void doTask() {
                try {
                    boolean fileExists = verifyFileExists(freq.fileOwner, freq.userFilePath);
                    if (!fileExists) {
                        client.sendTaskFail("File does not exist", clientTaskID);
                        return;
                    }

                    else {

                        // verify user has permission to download file
                        boolean canDownload = db.canRead(freq.username, freq.fileOwner, freq.userFilePath);
                        if (!canDownload && !db.userIsAdmin(freq.username)) {
                            client.sendTaskFail("User does not have permission to download file", clientTaskID);
                            return;
                        }
                    }
                }
                catch (SQLException e) {
                    client.sendTaskFail("Unable to access Database", clientTaskID);
                    return;
                }

                // lock file during download
                lockFile(new UserFile(freq.fileOwner, freq.userFilePath));

                try {
                    HashMap<String, Object> fileInfo;
                    try {
                        fileInfo = db.getFileChunks(freq.fileOwner, freq.userFilePath).get(0);
                    }
                    catch (SQLException e) {
                        fileInfo = null;
                    }

                    if (fileInfo == null || !this.sendFileChunks(fileInfo)) {
                        client.sendData(new Packet(new DataWithID(null, clientTaskID), PacketType.TASK_RESPONSE));
                    }
                }
                finally {
                    // unlock file after using
                    unlockFile(new UserFile(freq.fileOwner, freq.userFilePath));
                }
            }

        };

        this.tasks.addTask(t);
    }

    public boolean checkUserOnline(String username) {
        for (ClientConn conn : this.connections) {
            if (conn.username.equals(username)) return true;
        }
        return false;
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

    public FileContainerStatus getFileContainerStatus(String containerName) {
        FileMgrContainerConn fileServer = this.fileManagerContainers.get(containerName);
        if (fileServer == null) return null;
        CompletableFuture<FileContainerStatus> completable = new CompletableFuture<>();
        this.getFileContainerStatus(fileServer, completable);
        FileContainerStatus status = null;
        try {
            status = completable.get();
        }
        catch (InterruptedException | ExecutionException e) {
        }

        return status;
    }

    public void handleTaskResponse(DataWithID data) {
        this.tasks.sendResponse(data);
    }

    public synchronized void allocateFileContainerToUser(String username, FileMgrContainerConn fc) {
        FileMgrContainerConn[] containers = { fc };

        if (this.userAllowedFileConns.containsKey(username)) {
            containers = new FileMgrContainerConn[this.userAllowedFileConns.get(username).length + 1];
            System.arraycopy(this.userAllowedFileConns.get(username), 0, containers, 0, this.userAllowedFileConns.get(username).length);
            containers[containers.length - 1] = fc;
        }

        this.userAllowedFileConns.put(username, containers);

    }

    public synchronized FileMgrContainerConn roundRobinGetNextFileServer() {
        FileMgrContainerConn[] values = this.fileManagerContainers.values().toArray(new FileMgrContainerConn[0]);
        if (values.length == 0) return null;
        if (roundRobinIndex >= values.length) roundRobinIndex = 0;
        int i = roundRobinIndex;
        roundRobinIndex++;
        return values[i];
    }

    public synchronized void deleteUser(String username) throws SQLException {
        this.db.deleteUser(username);
        for (ClientConn conn : this.connections) {
            if (conn.username.equals(username)) {
                try {
                    conn.disconnect();
                }
                catch (IOException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
            }
        }
    }

    // delete user as a client task
    public synchronized void deleteUser(String username, ClientConn client, int clientTaskID) {
        Task t = new Task() {

            @Override
            public void doTask() {
                if (username.equals(client.username)) {
                    client.sendTaskFail("Cannot delete yourself", clientTaskID);
                }

                else {

                    try {
                        deleteUser(username);
                        client.sendData(new Packet(new DataWithID(true, clientTaskID), PacketType.TASK_RESPONSE));
                    }
                    catch (SQLException e) {
                        client.sendData(new Packet(new DataWithID(false, clientTaskID), PacketType.TASK_RESPONSE));
                    }
                }
            }

            @Override
            public void sendResponse(Object data) {
                throw new UnsupportedOperationException("Unimplemented");
            }

        };

        this.tasks.addTask(t);
    }

    public synchronized FileMgrContainerConn[] getFileServersForUpload() {

        ArrayList<FileMgrContainerConn> fileServers = new ArrayList<>();
        synchronized (this.fileManagerContainerLock) {
            int numFileServersRequired = (this.fileManagerContainers.size() < this.numFileContainersToUpload) ? this.fileManagerContainers.size() : this.numFileContainersToUpload;

            int fileServersObtained = 0;

            while (fileServersObtained < numFileServersRequired) {

                FileMgrContainerConn fileServer = this.roundRobinGetNextFileServer();

                if (fileServer == null) break;
                fileServers.add(fileServer);
                fileServersObtained++;
            }

            // for (FileMgrContainerConn fileServer : this.fileManagerContainers.values()) {
            // fileServers.add(fileServer);
            // fileServersObtained++;
            // if (fileServersObtained > this.numFileContainersToUpload) break;
            // }

            FileMgrContainerConn[] res = (fileServersObtained == numFileServersRequired && fileServersObtained != 0) ? (FileMgrContainerConn[]) fileServers.toArray(new FileMgrContainerConn[0]) : null;
            return res;
        }

    }

    public boolean handleFileChunkUpload(Chunk chunk, ClientConn client) {
        // lock file during upload
        lockFile(new UserFile(client.username, chunk.fileName));
        // simulate traffic delay
        int waitTime = this.getRandomWaitTime();
        try {
            Thread.sleep(waitTime);
        }
        catch (InterruptedException e) {
            e.printStackTrace();
        }

        if (chunk.index == 0) {
            FileMgrContainerConn[] fileServers = this.getFileServersForUpload();
            if (fileServers != null)
                this.userAllowedFileConns.put(client.username, fileServers);
            else {
                unlockFile(new UserFile(client.username, chunk.fileName));
                return false;
            }
        }

        FileMgrContainerConn[] fileConns = this.userAllowedFileConns.get(client.username);
        // if last chunk remove user from allowed file conns
        if (chunk.index == chunk.totalChunks - 1) this.userAllowedFileConns.remove(client.username);
        if (fileConns.length == 0) {
            unlockFile(new UserFile(client.username, chunk.fileName));
            return false;
        }

        boolean success = true;
        String username = client.username;
        HashMap<String, Object> data = new HashMap<>();
        data.put("chunk", chunk);
        data.put("username", username);

        for (FileMgrContainerConn fileConn : fileConns) {
            boolean res = fileConn.sendData(new Packet(data, PacketType.UPLOAD_FILE_CHUNK));
            if (!res) {
                success = false;
                break;
            }
        }

        unlockFile(new UserFile(client.username, chunk.fileName));
        return success;
    }

    LoadBalancer(String SQLip, int port) throws UnknownHostException, IOException, ClassNotFoundException, SQLException {
        GlobalLogger.logger.log(Level.INFO, "SQL IP: " + SQLip);
        LoadBalancer = new ServerSocket(port);

        GlobalLogger.logger.log(Level.INFO, "LoadBalancer started");
        String sqlurl = "jdbc:mysql://" + SQLip + ":3306/fileserver";
        this.db = new Database(sqlurl, username, password, false);

        Thread commandThread = new Thread(() -> {
            while (running) {
                this.enterCommand();
            }
        });
        commandThread.start();

        while (running) {
            Socket s = LoadBalancer.accept();
            this._handleInitialConnection(s);

            for (Connection conn : this.connections) {
                if (!conn.running) {
                    this.connections.remove(conn);
                }
            }

            GlobalLogger.logger.log(Level.INFO, s.getRemoteSocketAddress().toString() + " connected");
        }

    }

    public void enterCommand() {
        System.out.println("Enter command");
        Scanner sc = new Scanner(System.in);
        String command = sc.nextLine();
        if (command.equals("status")) {
            for (FileMgrContainerConn fileServer : this.fileManagerContainers.values()) {
                CompletableFuture<FileContainerStatus> completable = new CompletableFuture<>();
                this.getFileContainerStatus(fileServer, completable);
                completable.thenAccept((status) -> {
                    System.out.println("File Server: " + fileServer.name);
                    System.out.println("Num pending uploads: " + status.numPendingUploads);
                    System.out.println("Num pending downloads: " + status.numPendingDownloads);
                    System.out.println("Estimated time to complete uploads: " + status.estimatedTimeToCompleteUploads);
                    System.out.println("Estimated time to complete downloads: " + status.estimatedTimeToCompleteDownloads);
                    System.out.println("Time of last task started: " + status.timeOfLastTaskStarted);
                });
            }
        }

        if (command.equals("traffic")) {
            // sc.close();
            System.out.println("Enter traffic load");
            // sc = new Scanner(System.in);
            String load = "high";
            switch (load) {
            case "low":
                this.setTrafficLoad(TrafficLoad.LOW);
                break;
            case "medium":
                this.setTrafficLoad(TrafficLoad.MEDIUM);
                break;
            case "high":
                this.setTrafficLoad(TrafficLoad.HIGH);
                break;
            }
            this.setTrafficLoad(trafficLoad);
        }
        GlobalLogger.logger.log(Level.INFO, "Command entered: " + command);
    }

    public void shareFile(UserFile file, String whoTo, int clientTaskID, ClientConn client) {
        Task t = new Task() {

            @Override
            public void doTask() {
                try {
                    boolean res = db.shareFile(file, whoTo);
                    client.sendData(new Packet(new DataWithID(res, clientTaskID), PacketType.TASK_RESPONSE));

                }
                catch (SQLException e) {
                    client.sendData(new Packet(new DataWithID(false, clientTaskID), PacketType.TASK_RESPONSE));
                }
            }

            @Override
            public void sendResponse(Object data) {
                throw new UnsupportedOperationException("Unimplemented");
            }

        };

        this.tasks.addTask(t);
    }

    public UserFile[] getAllFiles(String username) throws SQLException {
        UserFile[] ownedfiles = db.getAllUserOwnedFiles(username);
        UserFile[] sharedfiles = db.getAllUserSharedFiles(username);
        ArrayList<UserFile> allfiles = new ArrayList<>();
        for (UserFile file : ownedfiles) {
            allfiles.add(file);
        }
        for (UserFile file : sharedfiles) {
            if (db.fileExists(file.owner, file.name)) {
                allfiles.add(file);
            }
        }

        return allfiles.toArray(new UserFile[0]);
    }

    public void getFileContainerStatus(FileMgrContainerConn fileServer, CompletableFuture<FileContainerStatus> completable) {
        Task t = new Task() {

            @Override
            public void doTask() {
                if (!fileServer.sendData(new Packet(this.taskID, PacketType.GET_STATUS))) {
                    response.complete(null);
                }
                else {
                    // Set a timeout for the response
                    CompletableFuture.runAsync(() -> {
                        try {
                            Thread.sleep(30000);
                            if (!response.isDone()) {
                                response.complete(null);
                            }
                        }
                        catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    });
                }
            }

            @Override
            public void sendResponse(Object data) {
                completable.complete((FileContainerStatus) data);
            }

        };

        this.tasks.addTask(t);

    }

    public boolean verifyUserCanDownload(String username, FileDownloadRequest freq) throws SQLException {
        // check file exists
        String owner = freq.fileOwner;
        String path = freq.userFilePath;

        return this.db.canRead(username, owner, path);
    }

}