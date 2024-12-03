package sys_software_project.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.UnknownHostException;
import java.util.ArrayList;

import sys_software_project.ClientType;
import sys_software_project.FileManagerContainer;
import sys_software_project.PacketType;

public class Server {

    @SuppressWarnings("unused")
    public static void main(String[] args) throws IOException, ClassNotFoundException {

        Server s = new Server(50);
    }

    private final ServerSocket server;
    public ArrayList<FileManagerContainer> FileManagerContainers = new ArrayList<>();
    public ArrayList<ClientConn> connections = new ArrayList<>();
    public boolean running = true;

    private void _handleInitialConnection(Socket s) throws IOException, ClassNotFoundException {
        Connection c = new Connection(s);
        Packet p = c.recvPacket();
        if (p.getRequestType() == PacketType.IDENTIFY) {
            if (p.data == null) {
                System.out.println("Unable to connect to client because data was null");
            } else {
                ClientType data = (ClientType) p.data;
                System.out.println(data);
                if (data == ClientType.END_USER) {;
                    ClientConn c2 = new ClientConn(c);
                    connections.add(c2);
                    c2.start();
                    c2.sendData(new Packet("hello", PacketType.NULL));
                }

            }
        }

    }

    Server(int port) throws UnknownHostException, IOException, ClassNotFoundException {
        server = new ServerSocket(port);
        System.out.println("Server started");
        while (running) {
            Socket s = server.accept();
            this._handleInitialConnection(s);

            for (Connection conn : this.connections) {
                if (!conn.running) {
                    this.connections.remove(conn);
                }
            }

            System.out.println(s.getRemoteSocketAddress().toString() + " connected");
        }

    }

}
