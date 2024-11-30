package sys_software_project;

import java.io.IOException;
import java.net.Socket;

import sys_software_project.server.Connection;
import sys_software_project.server.Packet;

public class Container {

    private Socket socket;
    private Connection server;
    private ClientType type;

    public Container(String ip, int port, ClientType type) throws IOException {
        this.socket = new Socket(ip, port);
        this.type = type;
        Packet p = new Packet(this.type, PacketType.IDENTIFY);
        this.server = new Connection(this.socket);
        this.server.sendData(p);
        System.out.println("connected");

        //this.server.start();
    }

}
