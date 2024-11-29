package sys_software_project.client;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;

import sys_software_project.server.Connection;
import sys_software_project.server.Packet;

public class Client {

    private Socket socket;
    private Connection server;

    public static void main(String[] args) throws IOException {
        Client c = new Client("localhost", 50);
        String s = "bruh";
        byte[] b = s.getBytes();
        c.server.sendData(new Packet(b, "kys"));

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
        } catch (UnknownHostException e) {
            System.out.println(e);
        }

    }
}
