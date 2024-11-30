package sys_software_project.client;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;

import sys_software_project.ClientType;
import sys_software_project.Container;
import sys_software_project.PacketType;
import sys_software_project.server.Connection;
import sys_software_project.server.Packet;

public class Client {

    private Socket socket;
    private Connection server;

    public static void main(String[] args) throws IOException {
        //Client c = new Client("localhost", 50);
        Container c2 = new Container("localhost", 50, ClientType.END_USER);

        while (true) {

        }
    }

    Client(String ip, int port) throws IOException {
        System.out.println("client");
        try {
            socket = new Socket(ip, port);
            System.out.println("connected");
            this.server = new Connection(socket);
            this.server.start();
            this.server.sendData(new Packet(ClientType.END_USER, PacketType.IDENTIFY));
        } catch (UnknownHostException e) {
            System.out.println(e);
        }

    }
}
