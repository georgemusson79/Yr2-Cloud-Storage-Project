package sys_software_project.server;

import java.net.Socket;

public class ClientConn extends Connection {

    public ClientConn(Socket dest) {
        super(dest);
    }

    @Override
    public void handlePacket(Packet p) {
        System.out.println(p.data);
    }

    public ClientConn(Connection c) {
        super(c);
    }

}
