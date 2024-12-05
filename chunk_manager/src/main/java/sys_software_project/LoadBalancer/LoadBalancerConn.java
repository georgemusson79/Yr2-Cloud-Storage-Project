package sys_software_project.LoadBalancer;

import java.net.Socket;

import sys_software_project.FileManagerContainer;

public class LoadBalancerConn extends Connection {

    private ConnectsToLoadBalancer client;

    public LoadBalancerConn(Socket dest, ConnectsToLoadBalancer client) {
        super(dest);
        this.client = client;

    }

    public void handlePacketAsEndUser(Packet p) {
        Client c=(Client)client;

        switch (p.getRequestType()) {
            case ACCEPT:

                break;
            case ASSIGN_ID:
                c.ID = (int) p.data;
                System.out.println("Assigned ID of "+c.ID);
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
            default:
                break;
            
        }
    }

    public void handlePacketAsFileManager(Packet p) {
        FileManagerContainer c = (FileManagerContainer) client;
        switch (p.getRequestType()) {
            case ACCEPT:
                break;
            case ASSIGN_ID:
                c.ID = (int) p.data;
                System.out.println("Assigned ID of "+c.ID);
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
            default:
                break;

        }
    }

    @Override
    public void handlePacket(Packet p) {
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

        System.out.println(p.data);
    }

}
