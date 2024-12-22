package sys_software_project.LoadBalancer;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.StreamCorruptedException;
import java.net.Socket;
import java.net.SocketException;

import sys_software_project.PacketType;

public class Connection extends Thread {

    public boolean valid = true;
    public Socket destination;
    private OutputStream os;
    private InputStream inputStream;
    private DataOutputStream writer;
    private ObjectOutputStream oos;
    private ObjectInputStream objectInputStream;

    public boolean running = true;

    public boolean sendData(byte[] data) {
        try {
            this.writer.write(data);
            this.writer.flush();
            return true;
        }
        catch (IOException e) {
            return false;
        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    public boolean sendData(Packet p) {
        try {
            if (this.objectInputStream == null) {
                return false;
            }
            this.oos.writeObject(p);
            this.oos.flush();
            return true;
        }
        catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Packet recvPacket() throws IOException, SocketException {
        try {
            Object obj = this.objectInputStream.readObject();
            return (Packet) obj;
        }
        catch (ClassNotFoundException | StreamCorruptedException e) {
            return new Packet("", PacketType.NULL);
        }
        catch (EOFException e) {
            return new Packet(null, PacketType.DISCONNECT);
        }
    }

    public byte[] recvData() throws IOException {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        byte[] bytes = new byte[1024];
        int bytesRead;
        while ((bytesRead = inputStream.read(bytes)) != -1) {
            stream.write(bytes, 0, bytesRead);
            if (bytes[bytesRead - 1] == 'e') {
                break;
            }
        }
        return stream.toByteArray();
    }

    public void disconnect() throws IOException {
        this.running = false;
        this.destination.close();
    }

    protected void manageConnection() throws IOException {
        while (running && valid) {

            try {
                Packet p = this.recvPacket();
                if (p.getRequestType() == PacketType.DISCONNECT) {
                    running = false;
                }
                else {
                    this.handlePacket(p);
                }

            }
            catch (SocketException e) {
                running = false;
                System.out.println("disconnected");
            }

        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    public Connection(Socket dest) {
        this.destination = dest;
        try {
            this.os = this.destination.getOutputStream();
            this.destination.setKeepAlive(true);
            // this.writer = new DataOutputStream(os);
            this.oos = new ObjectOutputStream(this.os);
            this.oos.flush();
            this.inputStream = this.destination.getInputStream();
            this.objectInputStream = new ObjectInputStream(this.inputStream);

        }
        catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void handlePacket(Packet p) throws IOException {
        // TODO update handlePacket

    }

    public Connection(Connection c) {
        this.os = c.os;
        this.inputStream = c.inputStream;
        this.objectInputStream = c.objectInputStream;
        this.destination = c.destination;
        this.oos = c.oos;
        this.writer = c.writer;
        this.running = c.running;
        c.valid = false;
    }

    @Override
    @SuppressWarnings("CallToPrintStackTrace")
    public void run() {
        try {
            this.manageConnection();
        }
        catch (IOException e) {

            e.printStackTrace();
        }

    }
}
