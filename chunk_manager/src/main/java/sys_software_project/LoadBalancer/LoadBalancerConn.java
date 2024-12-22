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

        switch (p.getRequestType()) {
        case ACCEPT:

            break;
        case ASSIGN_ID:
            c.ID = (int) p.data;
            System.out.println("Assigned ID of " + c.ID);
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
            DataWithID data = (DataWithID) p.data;
            c.tasks.getTask(data.ID).sendResponse(data.data);

        default:
            break;

        }
    }

    @Override
    protected void manageConnection() throws IOException {
        while (running && valid) {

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
                running = false;
                System.out.println("disconnected");
            }

        }
    }

    public void handlePacketAsFileManager(Packet p) throws IOException {
        FileManagerContainer c = (FileManagerContainer) client;

        if (p.getRequestType() == PacketType.ASSIGN_ID) {
            c.ID = (int) p.data;
            System.out.println("Assigned ID of " + c.ID);
            return;
        }

        HashMap<String, Object> data;
        data = (HashMap) p.data;
        int taskID = (int) data.get("taskID");
        int userID = (int) data.get("userID");

        switch (p.getRequestType()) {
        case ACCEPT:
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
        case ALLOCATE_SPACE:

            long kb = (long) data.get("kb");

            c.allocateSpace(kb, taskID, userID);
            break;
        case UPLOAD_FILE_CHUNK:
            Chunk uploadChunk = (Chunk) data.get("Chunk");
            c.uploadFileChunk(uploadChunk, userID, taskID);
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
