package sys_software_project.server;

import java.net.Socket;

public class FileMgrContainerConn extends Connection {

    public FileMgrContainerConn(Socket dest) {
        super(dest);
    }

    @Override
    public void handlePacket(Packet p) {

    }

    public FileMgrContainerConn(Connection c) {
        super(c);
    }

}
