package sys_software_project.LoadBalancer;

import java.net.Socket;

import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;
import sys_software_project.tasks.Task;


//link to the client that the load balancer holds

public class ClientConn extends Connection {

    private LoadBalancer loadBalancer;
    private Task currentTask = null;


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
                    System.out.println("done");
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

    public boolean setTask(Task t) {
        if (this.currentTask == null || this.currentTask.status == Status.COMPLETE) {
            this.currentTask = t;
            return true;
        }

        return false;
    }
    
    public Task getTask() {
        return this.currentTask;
    }

}
