package sys_software_project.LoadBalancer;

import java.net.Socket;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import sys_software_project.Chunk;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.client.FileDownloadRequest;
import sys_software_project.client.Status;
import sys_software_project.client.UserFile;
import sys_software_project.tasks.Task;

//link to the client that the load balancer holds

public class ClientConn extends Connection {

    public int sessionID;
    private LoadBalancer loadBalancer;
    private Task currentTask = null;
    public String username = "";

    public ClientConn(Socket dest, LoadBalancer loadBalancer) {
        super(dest);
        this.loadBalancer = loadBalancer;
    }

    public boolean sendResponse(Object data, int clientTaskID) {
        return this.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));
    }

    public boolean sendTaskFail(String msg, int clientTaskID) {
        return this.sendData(new Packet(new DataWithID(msg, clientTaskID), PacketType.TASK_FAILED));
    }

    public void terminate() {
        GlobalLogger.logger.log(Level.INFO, "client " + this.username + " disconnected");
        loadBalancer.connections.remove(this);
    }

    @Override
    public void handlePacket(Packet p) {

        GlobalLogger.logger.log(Level.INFO, p.getRequestType().toString());
        DataWithID dataWithID;
        int taskID;
        HashMap<String, Object> dataHashMap;

        switch (p.getRequestType()) {
        case DISCONNECT:
            this.terminate();
            break;

        case UPLOAD_FILE_CHUNK:
            Chunk chunk = (Chunk) p.data;
            this.loadBalancer.handleFileChunkUpload(chunk, this);

            break;
        case DOWNLOAD_FILE:
            dataWithID = (DataWithID) p.data;
            FileDownloadRequest freq = (FileDownloadRequest) dataWithID.data;

            this.loadBalancer.handleDownloadRequest(freq, this, dataWithID.ID);

            break;
        case ADD_USER:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            dataHashMap = (HashMap) dataWithID.data;
            this.loadBalancer.addUser((String) dataHashMap.get("username"), (String) dataHashMap.get("password"), false, this, taskID);
            break;

        case LOGIN:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            dataHashMap = (HashMap) dataWithID.data;
            this.loadBalancer.tryLogin((String) dataHashMap.get("username"), (String) dataHashMap.get("password"), taskID, this);
            break;
        case TASK_RESPONSE:
            dataWithID = (DataWithID) p.data;
            this.loadBalancer.handleTaskResponse(dataWithID);
            break;
        case REQUEST_FILENAMES:
            taskID = (int) p.data;
            new Thread(() -> {

                Packet reqResponse = new Packet(null, PacketType.TASK_RESPONSE);
                try {
                    UserFile[] files = this.loadBalancer.getAllFiles(this.username);
                    reqResponse.data = new DataWithID(files, taskID);

                    if (files.length == 0) {
                        reqResponse.data = new DataWithID("No files found", taskID);
                        reqResponse.requestType = PacketType.TASK_FAILED;
                    }

                    GlobalLogger.logger.log(Level.INFO, "Response recieved, sending files to client");

                }

                catch (SQLException e) {
                    reqResponse.data = new DataWithID("Error getting files", taskID);
                    reqResponse.requestType = PacketType.TASK_FAILED;
                }
                boolean sent = this.sendData(reqResponse);
                if (!sent) {
                    GlobalLogger.logger.log(Level.SEVERE, "Failed to send files to client");
                }

                else
                    GlobalLogger.logger.log(Level.INFO, "Sent files to client");

            }).start();

            break;
        case SHARE_FILE:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            HashMap<String, Object> info = (HashMap) dataWithID.data;
            UserFile file = (UserFile) info.get("file");
            file.owner = this.username;
            String whoTo = (String) info.get("whoTo");
            this.loadBalancer.shareFile(file, whoTo, taskID, this);
            break;

        case DELETE_FILE:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            UserFile fileToDelete = (UserFile) dataWithID.data;
            this.loadBalancer.deleteFile(fileToDelete.owner, fileToDelete.name, taskID, this);
            break;

        case DELETE_USER:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            String userToDelete = (String) dataWithID.data;
            this.loadBalancer.deleteUser(userToDelete, this, taskID);
            break;

        case REGISTER:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            dataHashMap = (HashMap) dataWithID.data;
            this.loadBalancer.addUser((String) dataHashMap.get("username"), (String) dataHashMap.get("password"), (boolean) dataHashMap.get("isAdmin"), this, taskID);
            break;

        case LOGOUT:
            this.username = "";
            break;

        default:
            break;
        }
    }

    public ClientConn(Connection c, LoadBalancer loadBalancer) {
        super(c);
        this.loadBalancer = loadBalancer;
    }

    public boolean setTask(Task t) {
        if (this.currentTask == null || this.currentTask.getStatus() == Status.COMPLETE) {
            this.currentTask = t;
            return true;
        }

        return false;
    }

    public Task getTask() {
        return this.currentTask;
    }

}
