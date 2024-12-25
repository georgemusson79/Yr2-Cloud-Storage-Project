package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import sys_software_project.ClientType;
import sys_software_project.PacketType;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;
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
        // c.uploadFile();
        c.addUser("bob", "steve");

        while (true) {
        }
    }

    public void addUser(String username, String password) {

        Task t = new Task() {

            CompletableFuture<Boolean> waiter = new CompletableFuture<>();
            boolean res = false;

            @Override
            public void sendResponse(Object data) {
                boolean res = (boolean) data;
                this.res = res;
                this.waiter.complete(res);

            }

            @Override
            public void doTask() {
                HashMap<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);

                if (!LoadBalancer.sendData(new Packet(new DataWithID(data, this.taskID), PacketType.ADD_USER))) {
                    System.out.println("Unable to connect to server");
                }
                try {
                    this.waiter.get();
                    if (res)
                        System.out.println("User added successfully");
                    else
                        System.out.println("Unable to add new user");

                    this.setStatus(Status.COMPLETE);
                }
                catch (InterruptedException | ExecutionException e) {

                    e.printStackTrace();
                }
            }

        };

        this.tasks.addTask(t);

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
