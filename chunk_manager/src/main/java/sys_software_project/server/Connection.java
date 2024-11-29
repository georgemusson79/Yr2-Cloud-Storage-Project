package sys_software_project.server;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;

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
        } catch (Exception e) {
            return false;
        }
    }

    public boolean sendData(Packet p) {
        try {
            this.oos.writeObject(p);
            this.writer.flush();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public Packet recvPacket() throws IOException, ClassNotFoundException {
        try {
            Packet p = (Packet) this.objectInputStream.readObject();
            return p;

        } catch (Exception e) {
            return null;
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

    private void manageConnection() throws IOException, ClassNotFoundException {
        while (running) {

            try {
                Packet p = this.recvPacket();

                System.out.println(p.getSize());
                System.err.println(p.getRequestType());

            } catch (SocketException e) {
                running = false;
                System.out.println("disconnected");
            }

        }
    }

    public Connection(Socket dest) {
        this.destination = dest;
        try {
            this.os = this.destination.getOutputStream();
            this.writer = new DataOutputStream(os);
            this.oos = new ObjectOutputStream(this.os);
            this.oos.flush();
            this.inputStream = this.destination.getInputStream();
            this.objectInputStream = new ObjectInputStream(this.inputStream);

        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    @Override
    public void run() {
        try {
            this.manageConnection();
        } catch (IOException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        } catch (ClassNotFoundException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }
}
