package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javax.naming.directory.InvalidAttributesException;

import sys_software_project.ClientType;
import sys_software_project.Json;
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
    public int sessionID;
    public String username;
    public boolean isAdmin;
    public boolean loggedIn = false;

    private CompletableFuture<Integer> initialiseSessionID = new CompletableFuture<>();

    public static void main(String[] args) throws IOException, InterruptedException, ExecutionException {
        Thread.sleep(2000);
        Client c = new Client("localhost", 50);
        c.login("tmp", "tmp");
        c.uploadFile();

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

            HashMap<String, Object> data = new HashMap<>();
            data.put("kind", this.getClientType());
            this.LoadBalancer.sendData(new Packet(data, PacketType.IDENTIFY));
            this.sessionID = initialiseSessionID.get();
        }
        catch (UnknownHostException e) {
            System.out.println(e);
        }

    }

    public void init(int sessionID) {
        this.initialiseSessionID.complete(sessionID);
    }

    public void uploadFile() {
        this.tasks.addTask(new ClientUploadFile(this));

    }

    public void login(String username, String password) {
        ClientTask loginTask = new ClientTask(this) {
            CompletableFuture<Map<String, Object>> completableFuture = new CompletableFuture<>();

            @Override
            public void sendResponse(Object data) {
                Map<String, Object> mapData = (HashMap) data;
                completableFuture.complete(mapData);
            }

            @Override
            public void doTask() {
                HashMap<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);
                LoadBalancer.sendData(new Packet(new DataWithID(data, taskID), PacketType.LOGIN));
                try {
                    Map<String, Object> res = completableFuture.get();
                    if ((boolean) res.get("success")) {
                        this.client.loggedIn = true;
                        System.out.println("Successfully logged in as " + username);
                        this.client.username = username;
                        if (res.containsKey("isAdmin")) this.client.isAdmin = (boolean) res.get("isAdmin");
                    }

                    else {
                        System.err.println("Unable to login with provided credentials");
                    }
                }
                catch (InterruptedException | ExecutionException e) {
                }

            }

        };

        this.tasks.addTask(loginTask);
    }

    @Override
    public ClientType getClientType() {
        return ClientType.END_USER;
    }
}
