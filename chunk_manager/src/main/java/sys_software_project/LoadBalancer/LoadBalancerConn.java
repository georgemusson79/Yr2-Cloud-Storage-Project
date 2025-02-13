package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.util.HashMap;
import java.util.logging.Level;
import sys_software_project.Chunk;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.client.UserFile;

public class LoadBalancerConn extends Connection {

    private ConnectsToLoadBalancer client;

    public LoadBalancerConn(Socket dest, ConnectsToLoadBalancer client) {
        super(dest);
        this.client = client;

    }

    public void handlePacketAsEndUser(Packet p) {
        // handles all packets sent to the client from the load balancer
        Client c = (Client) client;
        DataWithID data;

        switch (p.getRequestType()) {
        case DEBUG:
            GlobalLogger.logger.log(Level.INFO, "DEBUG: received packet");
            break;

        case ASSIGN_ID:
            GlobalLogger.logger.log(Level.INFO, "Assigned ID of " + p.data);
            c.init((int) p.data);
            break;
        case DISCONNECT:
            break;
        case DOWNLOAD_FILE:
            break;
        case IDENTIFY:
            break;
        case INVALID_RESPONSE:
            break;
        case NULL:
            break;

        case TASK_RESPONSE:
            data = (DataWithID) p.data;
            c.tasks.sendResponse(data);
            break;
        case TASK_FAILED:
            data = (DataWithID) p.data;
            c.tasks.sendFail(data);
            break;

        case CLIENT_UPDATE_FILES:
            c.ui.updateFiles();
            break;

        case DELETE_FILE:

        default:
            break;
        }

    }

    @Override
    protected void manageConnection() throws IOException {
        while (running) {

            try {
                Packet p = this.recvPacket();

                if (p.getRequestType() == PacketType.DISCONNECT) {
                    running = false;
                }
                else {
                    this.handlePacket(p);
                }

            }
            catch (SocketException e) {
                GlobalLogger.logger.log(Level.WARNING, "disconnected");
            }

        }

    }

    public void handlePacketAsFileManager(Packet p) throws IOException {
        // handles all packets sent to the file manager from the load balancer
        FileManagerContainer c = (FileManagerContainer) client;
        HashMap<String, Object> data = new HashMap<>();
        String username;

        if (p.getRequestType() == PacketType.ASSIGN_ID) {

            HashMap<String, Object> res = (HashMap) p.data;
            if ((boolean) res.get("success") == false) {
                GlobalLogger.logger.log(Level.SEVERE, "Unable to begin file server, name already taken");
                System.exit(1);
            }

            else {
                c.ID = (int) res.get("id");
                TrafficLoad trafficLoad = (TrafficLoad) res.get("baseTrafficLoad");
                c.setTrafficLoad(trafficLoad);
                GlobalLogger.logger.log(Level.INFO, "Assigned ID of " + c.ID);
            }
            return;

        }

        if (p.getRequestType() == PacketType.DEBUG) {

            GlobalLogger.logger.log(Level.INFO, "DEBUG: received packet");
            return;
        }

        int taskID;

        switch (p.getRequestType()) {
        case GET_STATUS:

            FileContainerStatus status = c.getStatus();
            taskID = (int) p.data;
            this.sendData(new Packet(new DataWithID(status, taskID), PacketType.TASK_RESPONSE));
            break;

        case SET_TRAFFIC_LOAD:
            TrafficLoad load = (TrafficLoad) p.data;
            c.setTrafficLoad(load);
            break;
        case DISCONNECT:
            break;
        case DOWNLOAD_FILE:
            data = (HashMap) p.data;
            taskID = (int) data.get("taskID");
            username = (String) data.get("username");
            String filePath = (String) data.get("serverFilePath");
            // c.downloadFileChunk(username, filePath, taskID);
            c.queueDownload(filePath, taskID, username);
            break;
        case IDENTIFY:
            break;
        case INVALID_RESPONSE:
            break;
        case NULL:
            break;

        case DELETE_FILE:
            DataWithID dataWithID = (DataWithID) p.data;
            data = (HashMap) dataWithID.data;
            taskID = dataWithID.ID;
            username = (String) data.get("owner");
            String fileToDelete = (String) data.get("filename");
            boolean res = c.deleteFile(username, fileToDelete);

            if (res) {
                this.sendData(new Packet(new DataWithID(true, taskID), PacketType.TASK_RESPONSE));
            }
            else {
                this.sendData(new Packet(new DataWithID(false, taskID), PacketType.TASK_FAILED));
            }
            break;

        case UPLOAD_FILE_CHUNK:
            data = (HashMap) p.data;
            Chunk uploadChunk = (Chunk) data.get("chunk");
            username = (String) data.get("username");
            c.queueUpload(uploadChunk, username);
            // c.uploadFileChunk(uploadChunk, username);
            break;
        case REQUEST_FILENAMES:
            // return all files to load balancer
            taskID = (int) p.data;
            FileHeader[] files = c.getAllFiles();
            this.sendData(new Packet(new DataWithID(files, taskID), PacketType.TASK_RESPONSE));
            break;

        default:
            break;

        }
    }

    @Override
    public void handlePacket(Packet p) throws IOException {
        switch (this.client.getClientType()) {

        case END_USER:
            this.handlePacketAsEndUser(p);
            break;

        case FILE_MANAGER:
            this.handlePacketAsFileManager(p);
            break;
        default:
            break;
        }

    }

}
