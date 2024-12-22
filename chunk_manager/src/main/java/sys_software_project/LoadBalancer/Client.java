package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.ClientType;
import sys_software_project.PacketType;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.tasks.ClientTask;
import sys_software_project.tasks.ClientUploadFile;
import sys_software_project.tasks.Task;

public final class Client implements ConnectsToLoadBalancer {

    private Socket socket;
    public TaskList tasks = new TaskList(true);
    public LoadBalancerConn LoadBalancer;
    public int ID;

    private CompletableFuture<Integer> initialiseUserID = new CompletableFuture<>();

    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException {
        Thread.sleep(2000);
        Client c = new Client("localhost", 50);
        c.uploadFile();

        while (true) {
        }
    }

    Client(String ip, int port) throws IOException, InterruptedException, ExecutionException {
        System.out.println("client");
        try {
            socket = new Socket(ip, port);
            System.out.println("connected");
            this.LoadBalancer = new LoadBalancerConn(socket, this);
            this.LoadBalancer.start();

            this.LoadBalancer.sendData(new Packet(this.getClientType(), PacketType.IDENTIFY));
            this.ID = initialiseUserID.get();
        }
        catch (UnknownHostException e) {
            System.out.println(e);
        }
    }

    public void init(int userID) {
        this.initialiseUserID.complete(userID);
    }

    public void uploadFile() {
        this.tasks.addTask(new ClientUploadFile(this));

    }

    @Override
    public ClientType getClientType() {
        return ClientType.END_USER;
    }
}
