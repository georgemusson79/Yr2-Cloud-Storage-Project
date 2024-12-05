package sys_software_project.LoadBalancer;

import java.net.Socket;

public class FileMgrContainerConn extends Connection {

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
        // TODO update handlePacket
        
    }

}
