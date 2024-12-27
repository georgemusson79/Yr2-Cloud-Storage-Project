package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.lang.reflect.Array;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.UnknownHostException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;

import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.PacketType;
import sys_software_project.SQL.Database;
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
    public ArrayList<FileMgrContainerConn> fileManagerContainers = new ArrayList<>();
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
                    for (FileMgrContainerConn fileConn : this.fileManagerContainers) {
                        if (fileConn.name.equals(name)) success = false;
                    }

                    FileMgrContainerConn fileConn = new FileMgrContainerConn(c, this, name);

                    if (success) {
                        id = this.fileMgrIDCount;
                        this.fileMgrIDCount++;
                        fileManagerContainers.add(fileConn);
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

    public void tryLogin(String username, String password, int clientTaskID, ClientConn client) {
        this.tasks.addTask(new TryLogin(db, username, password, client, clientTaskID));
    }

    public void addUser(String username, String password, boolean isAdmin, ClientConn client, int clientTaskID) {
        this.tasks.addTask(new AddUserToDB(db, username, password, isAdmin, client, clientTaskID));
    }

    public boolean addUserFile(String serverFilePath, String clientDisplayFilePath, String username) {
        try {
            return this.db.addFile(serverFilePath, clientDisplayFilePath, username);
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
        Task t = new RequestStorageSpace(req, this.fileManagerContainers.get(0), client, this);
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

        this.db = new Database(url, username, password, false);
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
