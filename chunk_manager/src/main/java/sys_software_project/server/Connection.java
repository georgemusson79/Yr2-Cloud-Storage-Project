package sys_software_project.server;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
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
        } catch (IOException e) {
            return false;
        }
    }

    @SuppressWarnings("CallToPrintStackTrace")
    public boolean sendData(Packet p) {
        try {
            this.oos.writeObject(p);
            this.oos.flush();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Packet recvPacket() throws IOException, SocketException {
        try {
            Object obj = this.objectInputStream.readObject();
            return (Packet) obj;
        } catch (ClassNotFoundException | StreamCorruptedException e) {
            return new Packet("", PacketType.NULL);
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

    public void disconnect() {
        this.running = false;

    }

    private void manageConnection() throws IOException {
        while (running) {

            try {
                Packet p = this.recvPacket();
            } catch (SocketException e) {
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
            //this.writer = new DataOutputStream(os);
            this.oos = new ObjectOutputStream(this.os);
            this.oos.flush();
            this.inputStream = this.destination.getInputStream();
            this.objectInputStream = new ObjectInputStream(this.inputStream);

        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    @Override
    @SuppressWarnings("CallToPrintStackTrace")
    public void run() {
        try {
            this.manageConnection();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }

    }
}
