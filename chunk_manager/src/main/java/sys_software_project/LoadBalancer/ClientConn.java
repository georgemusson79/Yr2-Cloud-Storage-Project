package sys_software_project.LoadBalancer;

import java.net.Socket;

import sys_software_project.client.FileUploadRequest;


//link to the client that the load balancer holds

public class ClientConn extends Connection {

    private LoadBalancer loadBalancer;

    public ClientConn(Socket dest, LoadBalancer loadBalancer) {
        super(dest);
        this.loadBalancer = loadBalancer;
    }

    @Override
    public void handlePacket(Packet p) {

        System.out.println(p.getRequestType());
        switch (p.getRequestType()) {
            case UPLOAD_FILE:
                try {
                    FileUploadRequest req = (FileUploadRequest) p.data;
                    this.loadBalancer.handleFileUploadRequest(req);
                } catch (ClassCastException e) {
                    System.out.println("data is not of the correct type");
                }
                
                break;
            case DOWNLOAD_FILE:

                break;
        
            default:
                break;
        }
    }

    public ClientConn(Connection c, LoadBalancer loadBalancer) {
        super(c);
        this.loadBalancer = loadBalancer;
    }

}
