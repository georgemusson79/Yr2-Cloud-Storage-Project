package sys_software_project.LoadBalancer;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

import sys_software_project.Chunk;
import sys_software_project.ChunkStream;
import sys_software_project.ClientType;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.UI.ClientUI;
import sys_software_project.client.FileDownloadRequest;
import sys_software_project.client.LocalDB;
import sys_software_project.client.Status;
import sys_software_project.tasks.ClientTask;

import sys_software_project.tasks.Task;
import sys_software_project.client.UserFile;

public final class Client implements ConnectsToLoadBalancer {

    private Socket socket;
    public TaskList tasks = new TaskList(true);
    public LoadBalancerConn LoadBalancer;
    public int sessionID;
    public String username;
    public boolean isAdmin;
    public boolean loggedIn = false;
    public ClientUI ui;
    public LocalDB db;

    private CompletableFuture<Integer> initialiseSessionID = new CompletableFuture<>();
    private String ip;
    private int port;

    public String getIP() {
        return this.ip;
    }

    public int getPort() {
        return this.port;
    }

    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException, SQLException, ClassNotFoundException {
        Class.forName("org.sqlite.JDBC");
        Thread.sleep(1000);
        int targetPort = 50;
        String targetIP = "localhost";
        if (args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if (args[i].equals("-ip") && i + 1 < args.length) {
                    targetIP = args[i + 1];
                }
                else if (args[i].equals("-port") && i + 1 < args.length) {
                    try {
                        targetPort = Integer.parseInt(args[i + 1]);
                    }
                    catch (NumberFormatException e) {
                        GlobalLogger.logger.log(Level.WARNING, "Invalid port number, using default port 50");
                    }
                }
            }
        }

        Client c = new Client(targetIP, targetPort);
        ClientUI.setClientInstance(c);
        boolean connectionSuccess = c.connectToLoadBalancer();
        ClientUI.init(connectionSuccess);
    }

    public void logout() {
        this.loggedIn = false;
        this.username = null;
        this.isAdmin = false;
        this.LoadBalancer.sendData(new Packet(null, PacketType.LOGOUT));
        try {
            // prevents user from being logged in when they open the app again
            this.db.setLogin(null, null);
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void commandRunner() throws IOException {
        String os = System.getProperty("os.name");
        String app = (os.equals("Windows")) ? "cmd.exe" : "bash";
        ProcessBuilder pb = new ProcessBuilder(app);
        pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
        pb.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process p = pb.start();

    }

    public boolean deleteFile(String owner, String filename) {
        ClientTask t = new ClientTask(this) {

            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                String res = (String) data;
                if (res.equals(""))
                    this.response.complete(true);
                else
                    this.response.complete(false);

            }

            @Override
            public void doTask() {

                UserFile file = new UserFile(true, true, true, filename, owner);

                if (!LoadBalancer.sendData(new Packet(new DataWithID(file, this.taskID), PacketType.DELETE_FILE))) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to connect to server");
                }
                try {
                    this.response.get();
                    if (res)
                        GlobalLogger.logger.log(Level.INFO, "File deleted successfully");
                    else
                        GlobalLogger.logger.log(Level.WARNING, "Unable to delete file");

                    ui.updateFiles();
                }
                catch (InterruptedException | ExecutionException e) {

                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);
        return true;
    }

    public boolean deleteUser(String username) {
        Task t = new Task() {

            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                boolean res = (boolean) data;
                this.res = res;
                this.response.complete(res);

            }

            @Override
            public void doTask() {

                if (!LoadBalancer.sendData(new Packet(new DataWithID(username, this.taskID), PacketType.DELETE_USER))) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to connect to server");
                }
                try {
                    this.response.get();
                    if (res)
                        GlobalLogger.logger.log(Level.INFO, "User deleted successfully");
                    else
                        GlobalLogger.logger.log(Level.WARNING, "Unable to delete user");

                    this.setStatus(Status.COMPLETE);
                }
                catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);
        return true;
    }

    public boolean shareFile(String whoTo, String filePath, boolean canWrite, boolean canRead) {
        Task t = new Task() {

            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                boolean res = (boolean) data;
                this.res = res;
                this.response.complete(res);

            }

            @Override
            public void doTask() {

                // owner is null as the load balancer will determine the owner
                UserFile file = new UserFile(false, canWrite, canRead, filePath, null);
                HashMap<String, Object> data = new HashMap<>();
                data.put("file", file);
                data.put("whoTo", whoTo);

                if (!LoadBalancer.sendData(new Packet(new DataWithID(data, this.taskID), PacketType.SHARE_FILE))) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to connect to server");
                }
                try {
                    this.response.get();
                    if (res)
                        GlobalLogger.logger.log(Level.INFO, "File shared successfully");
                    else
                        GlobalLogger.logger.log(Level.WARNING, "Unable to share file");

                    this.setStatus(Status.COMPLETE);
                }
                catch (InterruptedException | ExecutionException e) {

                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);
        return true;
    }

    // returns a list of the all the files this user owns as well as files shared
    // with them
    public UserFile[] getUserFiles() throws InterruptedException, ExecutionException {
        CompletableFuture<UserFile[]> awaitList = new CompletableFuture<>();
        Task t = new Task() {

            public void sendFail(String msg) {
                if (msg.equals("No files found"))
                    awaitList.complete(new UserFile[0]);
                else
                    awaitList.complete(null);
                super.sendFail(msg);
            }

            @Override
            public void sendResponse(Object data) {
                this.completeResponse(data);
            }

            @Override
            public void doTask() {

                LoadBalancer.sendData(new Packet(this.taskID, PacketType.REQUEST_FILENAMES));

                UserFile[] results = (UserFile[]) this.awaitResponse();
                ArrayList<UserFile> ownedFiles = new ArrayList<>();
                ArrayList<UserFile> sharedFiles = new ArrayList<>();

                for (UserFile file : results) {
                    if (file.owner.equals(username)) {
                        ownedFiles.add(file);
                    }
                    else {
                        sharedFiles.add(file);
                    }
                }

                // synchronise local db with server
                db.storeOwnedFiles(ownedFiles.stream().map(f -> f.name).toArray(String[]::new));
                db.storeSharedFiles(sharedFiles.toArray(new UserFile[sharedFiles.size()]));

                GlobalLogger.logger.log(Level.INFO, "fetched results");
                awaitList.complete(results);
            }

        };

        this.tasks.addTask(t);

        return awaitList.get();
    }

    public void addUser(String username, String password) {

        Task t = new Task() {

            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                boolean res = (boolean) data;
                this.res = res;
                this.response.complete(res);

            }

            @Override
            public void doTask() {
                HashMap<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);

                if (!LoadBalancer.sendData(new Packet(new DataWithID(data, this.taskID), PacketType.ADD_USER))) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to connect to server");
                }
                try {
                    this.response.get();
                    if (res)
                        GlobalLogger.logger.log(Level.INFO, "User added successfully");
                    else
                        GlobalLogger.logger.log(Level.WARNING, "Unable to add new user");

                    this.setStatus(Status.COMPLETE);
                }
                catch (InterruptedException | ExecutionException e) {

                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);

    }

    public Client(String ip, int port) throws IOException, InterruptedException, ExecutionException, SQLException {
        this.db = new LocalDB();
        this.ip = ip;
        this.port = port;
        GlobalLogger.logger.log(Level.INFO, "client");

    }

    public boolean connectToLoadBalancer() {
        try {
            socket = new Socket(ip, port);
            GlobalLogger.logger.log(Level.INFO, "connected");
            this.LoadBalancer = new LoadBalancerConn(socket, this);
            this.LoadBalancer.start();

            HashMap<String, Object> data = new HashMap<>();
            data.put("kind", this.getClientType());
            this.LoadBalancer.sendData(new Packet(data, PacketType.IDENTIFY));
            this.sessionID = initialiseSessionID.get();
            return true;
        }
        catch (IOException | InterruptedException | ExecutionException e) {
            GlobalLogger.logger.log(Level.SEVERE, e.toString());
            return false;
        }
    }

    public void init(int sessionID) {
        this.initialiseSessionID.complete(sessionID);
    }

    public String downloadFile(String downloadPath, String filePath, String owner) {
        CompletableFuture<String> await = new CompletableFuture<>();
        ClientTask t = new ClientTask(this) {
            int loadBalancerTaskID;
            FileOutputStream fos;
            SecretKey key = null;

            @Override
            public void sendFail(String msg) {
                super.sendFail(msg);
                if (this.fos != null) {
                    try {
                        this.fos.close();
                    }
                    catch (IOException e) {
                    }
                }

                await.complete(msg);
                this.response.complete(null);
                this.setStatus(Status.COMPLETE);
            }

            @Override
            public void sendResponse(Object data) {
                if (data == null) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to download file: file doesnt exist or is inaccessible");
                }

                this.response.complete(data);
            }

            @Override
            public void doTask() {
                try {

                    // verify file exists and download first chunk
                    FileDownloadRequest freq = new FileDownloadRequest(username, filePath, owner);
                    this.response = new CompletableFuture<>();

                    LoadBalancer.sendData(new Packet(new DataWithID(freq, taskID), PacketType.DOWNLOAD_FILE));

                    // wait for decryption key
                    HashMap<String, Object> hashMapForKey = (HashMap) this.response.get();
                    this.response = new CompletableFuture<>();

                    if (hashMapForKey == null) return;

                    this.key = (SecretKey) hashMapForKey.get("secretKey");
                    int lbTaskID = (int) hashMapForKey.get("lbTaskID");
                    this.client.LoadBalancer.sendData(new Packet(new DataWithID(true, lbTaskID), PacketType.TASK_RESPONSE));

                    // hashmap contaning first chunk
                    HashMap<String, Object> hashMap = (HashMap) this.response.get();

                    this.response = new CompletableFuture<>();
                    int chunksCount = (int) hashMap.get("numChunks");
                    Chunk c = (Chunk) hashMap.get("chunk");
                    if (this.key != null) c.decryptData(key);
                    this.loadBalancerTaskID = (int) hashMap.get("loadBalancerTaskID");

                    // create file to store chunks
                    File f = new File(downloadPath);
                    if (!f.exists()) {
                        if (!(f.getParentFile() == null)) f.getParentFile().mkdirs();
                    }
                    this.fos = new FileOutputStream(f);
                    this.fos.write(c.data);
                    GlobalLogger.logger.log(Level.INFO, "recieved chunk " + c.index);
                    this.response = new CompletableFuture<>();

                    // send response to loadbalancer to recieve next chunk
                    LoadBalancer.sendData(new Packet(new DataWithID(true, this.loadBalancerTaskID), PacketType.TASK_RESPONSE));

                    int i = 1;
                    GlobalLogger.logger.log(Level.INFO, String.valueOf(chunksCount - 1));
                    while (i < chunksCount) {

                        hashMap = (HashMap) this.response.get();
                        if (hashMap == null) return;
                        c = (Chunk) hashMap.get("chunk");
                        if (this.key != null) c.decryptData(key);
                        GlobalLogger.logger.log(Level.INFO, "recieved chunk " + c.index);

                        this.fos.write(c.data);
                        this.response = new CompletableFuture<>();
                        LoadBalancer.sendData(new Packet(new DataWithID(true, this.loadBalancerTaskID), PacketType.TASK_RESPONSE));
                        i++;

                    }
                    this.fos.flush();
                    this.fos.close();
                    GlobalLogger.logger.log(Level.INFO, "all chunks written");
                    this.fos = null;
                    await.complete(null);

                }
                catch (InterruptedException | ExecutionException | IOException | InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException | InvalidAlgorithmParameterException | IllegalBlockSizeException | BadPaddingException e) {
                }

            }

        };

        this.tasks.addTask(t);

        try {
            return await.get();
        }
        catch (InterruptedException | ExecutionException e) {
            return null;
        }

    }

    public void uploadFile(String filepath) throws IOException {
        // this.tasks.addTask(new ClientUploadFile(this, onComplete, filepath));
        File f = new File(filepath);

        ChunkStream stream = new ChunkStream(4000, filepath);
        Chunk chunk;
        SecretKey key = Chunk.genSecretKey();

        while ((chunk = stream.getNextChunk()) != null) {

            chunk.key = key;
            try {
                chunk.encryptData(key);
            }
            catch (InvalidKeyException | NoSuchAlgorithmException | NoSuchPaddingException | InvalidAlgorithmParameterException | IllegalBlockSizeException | BadPaddingException e) {
            }
            this.LoadBalancer.sendData(new Packet(chunk, PacketType.UPLOAD_FILE_CHUNK));
            GlobalLogger.logger.log(Level.INFO, "sent chunk " + chunk.index);
        }
    }

    public boolean login(String username, String password) {

        CompletableFuture<Boolean> await = new CompletableFuture<>();
        ClientTask loginTask = new ClientTask(this) {

            @Override
            public void sendResponse(Object data) {
                Map<String, Object> mapData = (HashMap) data;
                response.complete(mapData);
            }

            @Override
            public void doTask() {
                HashMap<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);
                LoadBalancer.sendData(new Packet(new DataWithID(data, taskID), PacketType.LOGIN));
                try {
                    Map<String, Object> res = (Map<String, Object>) response.get();
                    if ((boolean) res.get("success")) {
                        this.client.loggedIn = true;
                        GlobalLogger.logger.log(Level.INFO, "Successfully logged in as " + username);
                        this.client.username = username;
                        if (res.containsKey("userIsAdmin")) this.client.isAdmin = (boolean) res.get("userIsAdmin");
                        try {

                            // store login details in local db allowing user to automatically login next
                            // time they open the app
                            db.setLogin(username, password);
                        }
                        catch (SQLException e) {

                        }
                        await.complete(true);
                    }

                    else {
                        GlobalLogger.logger.log(Level.WARNING, "Unable to login with provided credentials");
                        await.complete(false);
                    }
                }
                catch (InterruptedException | ExecutionException e) {
                    await.complete(false);
                }

            }

        };

        this.tasks.addTask(loginTask);
        try {
            return await.get();
        }
        catch (InterruptedException | ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public ClientType getClientType() {
        return ClientType.END_USER;
    }

    public boolean register(String username2, String password, boolean isAdmin) throws InterruptedException, ExecutionException {
        CompletableFuture<Boolean> await = new CompletableFuture<>();
        Task t = new Task() {

            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                boolean res = (boolean) data;
                this.res = res;
                this.response.complete(res);

            }

            @Override
            public void doTask() {
                HashMap<String, Object> data = new HashMap<>();
                data.put("username", username2);
                data.put("password", password);
                data.put("isAdmin", isAdmin);

                if (!LoadBalancer.sendData(new Packet(new DataWithID(data, this.taskID), PacketType.REGISTER))) {
                    GlobalLogger.logger.log(Level.SEVERE, "Unable to connect to server");
                    await.complete(false);
                }
                try {
                    this.response.get();
                    if (res) {
                        GlobalLogger.logger.log(Level.INFO, "User registered successfully");
                        await.complete(true);
                    }
                    else {
                        GlobalLogger.logger.log(Level.WARNING, "Unable to register new user");
                        await.complete(false);
                    }

                    this.setStatus(Status.COMPLETE);
                }
                catch (InterruptedException | ExecutionException e) {

                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);
        return await.get();
    }

    public UserFile[] getuserOwnedFiles() throws InterruptedException, ExecutionException {
        UserFile[] files = this.getUserFiles();
        HashSet<UserFile> ownedFiles = new HashSet<>();
        for (UserFile file : files) {
            if (file.owner.equals(this.username)) {
                ownedFiles.add(file);
            }
        }

        // synchronise local db with server
        this.db.storeOwnedFiles(ownedFiles.stream().map(f -> f.name).toArray(String[]::new));
        return ownedFiles.toArray(new UserFile[ownedFiles.size()]);
    }

    public UserFile[] getSharedFiles() throws InterruptedException, ExecutionException {
        UserFile[] files = this.getUserFiles();
        ArrayList<UserFile> sharedFiles = new ArrayList<>();
        for (UserFile file : files) {
            if (!file.owner.equals(this.username)) {
                sharedFiles.add(file);
            }
        }

        // synchronise local db with server
        this.db.storeSharedFiles(sharedFiles.toArray(new UserFile[sharedFiles.size()]));
        return sharedFiles.toArray(new UserFile[sharedFiles.size()]);

    }
}
