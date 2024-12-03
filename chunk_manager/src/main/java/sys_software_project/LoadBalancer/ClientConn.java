package sys_software_project.LoadBalancer;

import java.net.Socket;

public class ClientConn extends Connection {

    private LoadBalancer loadBalancer;

    public ClientConn(Socket dest, LoadBalancer loadBalancer) {
        super(dest);
        this.loadBalancer = loadBalancer;
    }

    @Override
    public void handlePacket(Packet p) {
        System.out.println(p.data);
    }

    public ClientConn(Connection c, LoadBalancer loadBalancer) {
        super(c);
        this.loadBalancer = loadBalancer;
    }

}
