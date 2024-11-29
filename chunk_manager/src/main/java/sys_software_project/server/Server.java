package sys_software_project.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.UnknownHostException;
import java.util.ArrayList;

public class Server {

    public static void main(String[] args) throws IOException {

        Server s = new Server(50);
    }

    private final ServerSocket server;
    public ArrayList<Connection> connections = new ArrayList<>();
    public boolean running = true;

    Server(int port) throws UnknownHostException, IOException {
        server = new ServerSocket(port);
        System.out.println("Server started");
        while (running) {
            Socket s = server.accept();
            Connection c = new Connection(s);
            connections.add(c);
            c.start();
            c.sendData(new Packet("ah".getBytes(), "yipee"));
            for (Connection conn : this.connections) {
                if (!conn.running) {
                    this.connections.remove(conn);
                }
            }

            System.out.println(s.getRemoteSocketAddress().toString() + " connected");
        }

    }

}
