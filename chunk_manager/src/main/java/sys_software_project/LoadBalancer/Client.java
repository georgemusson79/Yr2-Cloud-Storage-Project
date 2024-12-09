package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;

import sys_software_project.ClientType;
import sys_software_project.PacketType;
import sys_software_project.client.FileUploadRequest;

public final class Client implements ConnectsToLoadBalancer {

    private Socket socket;
    private Connection LoadBalancer;
    public int ID;

    public static void main(String[] args) throws IOException, InterruptedException {
        Thread.sleep(2000);
        Client c = new Client("localhost", 50);
        c.uploadFile();

        while (true) {
        }
    }

    Client(String ip, int port) throws IOException {
        System.out.println("client");
        try {
            socket = new Socket(ip, port);
            System.out.println("connected");
            this.LoadBalancer = new LoadBalancerConn(socket, this);
            this.LoadBalancer.sendData(new Packet(this.getClientType(), PacketType.IDENTIFY));
            this.LoadBalancer.start();
        } catch (UnknownHostException e) {
            System.out.println(e);
        }
    }

    public void uploadFile() {
        this.LoadBalancer.sendData(new Packet(new FileUploadRequest(this.ID, "/", 100), PacketType.UPLOAD_FILE));
    }
    
  

    @Override
    public ClientType getClientType() {
        return ClientType.END_USER;
    }
}
