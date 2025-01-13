package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import java.util.HashMap;

import sys_software_project.Chunk;
import sys_software_project.PacketType;

public class LoadBalancerConn extends Connection {

    private ConnectsToLoadBalancer client;

    public LoadBalancerConn(Socket dest, ConnectsToLoadBalancer client) {
        super(dest);
        this.client = client;

    }

    public void handlePacketAsEndUser(Packet p) {
        Client c = (Client) client;
        DataWithID data;

        switch (p.getRequestType()) {
        case DEBUG:
            System.out.println("DEBUG: recieved packet");
            break;
        case ACCEPT:

            break;
        case ASSIGN_ID:
            System.out.println("Assigned ID of " + p.data);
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
        case REJECT:
            break;
        case UPLOAD_FILE:
            break;
        case TASK_RESPONSE:
            data = (DataWithID) p.data;
            c.tasks.sendResponse(data);
            break;
        case TASK_FAILED:
            data = (DataWithID) p.data;
            c.tasks.sendFail(data);
            break;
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
                    // running = false;
                }
                else {
                    this.handlePacket(p);
                }

            }
            catch (SocketException e) {
                // running = false;
                System.out.println("disconnected");
            }

        }

    }

    public void handlePacketAsFileManager(Packet p) throws IOException {
        FileManagerContainer c = (FileManagerContainer) client;

        if (p.getRequestType() == PacketType.ASSIGN_ID) {

            HashMap<String, Object> res = (HashMap) p.data;
            if ((boolean) res.get("success") == false) {
                System.err.println("Unable to begin file server, name already taken");
                System.exit(1);
            }

            else {
                c.ID = (int) res.get("id");
                System.out.println("Assigned ID of " + c.ID);
            }
            return;

        }

        if (p.getRequestType() == PacketType.DEBUG) {

            System.out.println("DEBUG: recieved packet");
            return;
        }

        HashMap<String, Object> data;
        data = (HashMap) p.data;
        int taskID = (int) data.get("taskID");
        String username = (String) data.get("username");

        switch (p.getRequestType()) {
        case ACCEPT:
            break;

        case DISCONNECT:
            break;
        case DOWNLOAD_FILE:
            String filePath = (String) data.get("serverFilePath");
            c.downloadFileChunk(username, filePath, taskID);
            break;
        case IDENTIFY:
            break;
        case INVALID_RESPONSE:
            break;
        case NULL:
            break;
        case REJECT:
            break;
        case UPLOAD_FILE:
            break;
        case ALLOCATE_SPACE:

            long kb = (long) data.get("kb");

            c.allocateSpace(kb, taskID, username);
            break;
        case UPLOAD_FILE_CHUNK:
            Chunk uploadChunk = (Chunk) data.get("chunk");
            c.uploadFileChunk(uploadChunk, username, taskID);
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
