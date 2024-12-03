package sys_software_project.LoadBalancer;

import java.net.Socket;

public class LoadBalancerConn extends Connection {

    private ConnectsToLoadBalancer client;

    public LoadBalancerConn(Socket dest, ConnectsToLoadBalancer client) {
        super(dest);
        this.client = client;

    }

    @Override
    public void handlePacket(Packet p) {
        System.out.println(p.data);
    }

}
