package sys_software_project.client;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;

import sys_software_project.server.Connection;

public class Client {

    private Socket socket;
    private Connection server;

    public static void main(String[] args) throws IOException {
        Client c = new Client("localhost", 50);
        c.server.sendData("eeee".getBytes());

        while (true) {

        }
    }

    Client(String ip, int port) throws IOException {
        System.out.println("client");
        try {
            socket = new Socket(ip, port);
            System.out.println("connected");
            this.server = new Connection(socket);
        } catch (UnknownHostException e) {
            System.out.println(e);
        }

    }
}
