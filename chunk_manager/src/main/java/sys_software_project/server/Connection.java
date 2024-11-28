package sys_software_project.server;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketException;

public class Connection extends Thread {

    public Socket destination;
    private OutputStream os;
    private InputStream inputStream;
    private DataOutputStream writer;

    public boolean running = true;

    public boolean sendData(byte[] data) throws IOException {
        this.writer.write(data);
        this.writer.flush();
        return true;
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
                byte[] data = this.recvData();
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
            this.inputStream = this.destination.getInputStream();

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
        }
    }
}
