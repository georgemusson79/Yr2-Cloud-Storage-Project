package sys_software_project;

import java.io.IOException;
import java.net.Socket;

import sys_software_project.server.Connection;
import sys_software_project.server.ConnectsToLoadBalancer;
import sys_software_project.server.Packet;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private Socket socket;
    private Connection server;

    public FileManagerContainer(String ip, int port) throws IOException {
        this.socket = new Socket(ip, port);
        Packet p = new Packet(ClientType.FILE_MANAGER, PacketType.IDENTIFY);
        this.server = new Connection(this.socket);
        this.server.sendData(p);
        System.out.println("connected");

        this.server.start();
    }

    @Override
    public ClientType getClientType() {
        return ClientType.FILE_MANAGER;
    }

}
