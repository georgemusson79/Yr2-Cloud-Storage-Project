package sys_software_project.server;

import java.net.Socket;

public class LoadBalancerConn extends Connection {

    public LoadBalancerConn(Socket dest) {
        super(dest);
    }

    @Override
    public void handlePacket(Packet p) {
        System.out.println(p.data);
    }

}
