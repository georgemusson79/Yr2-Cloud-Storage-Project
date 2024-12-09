package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;

//handles all data recieved by the load balancer from the file managers

public class FileMgrContainerConn extends Connection {

    public static void main(String[] args) throws IOException, InterruptedException {
        Thread.sleep(1000);
        FileManagerContainer c2 = new FileManagerContainer("localhost", 50);
    }

    private LoadBalancer loadBalancer;


    public FileMgrContainerConn(Socket dest, LoadBalancer loadBalancer) {
        super(dest);
        this.loadBalancer = loadBalancer;
    }

    public FileMgrContainerConn(Connection c, LoadBalancer loadBalancer) {
        super(c);
        this.loadBalancer = loadBalancer;
    }

    @Override
    public void handlePacket(Packet p) {
        switch (p.getRequestType()) {
            case ACCEPT:
                break;
            case ALLOCATE_SPACE:
                break;
            case ASSIGN_ID:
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
                loadBalancer.handleTaskResponse((DataWithID)p.data);
                break;
            default:
                break;
            
        }
        
    }

}
