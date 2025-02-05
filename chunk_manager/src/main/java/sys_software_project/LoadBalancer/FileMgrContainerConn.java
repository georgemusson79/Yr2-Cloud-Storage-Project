package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.crypto.SecretKey;

import sys_software_project.Misc;
import sys_software_project.PacketType;
import sys_software_project.tasks.Task;

//handles all data recieved by the load balancer from the file managers

public class FileMgrContainerConn extends Connection {

    private static final Logger logger = Logger.getLogger(FileMgrContainerConn.class.getName());

    public static void main(String[] args) throws IOException, InterruptedException {
        // file containers cannot start at exactly the same time as each other
        Thread.sleep((long) (1000 + Math.random() * 1000));
        String randomName = Misc.generateRandomString(16);

        if (args.length > 0) {
            randomName = args[0];
        }
        String ip = "localhost";
        FileManagerContainer c2 = new FileManagerContainer(ip, 50, randomName, SchedulingMethod.SHORTEST_JOB_FIRST, SchedulingMethod.FCFS, TrafficLoad.LOW);
    }

    private LoadBalancer loadBalancer;
    public String name;

    public FileMgrContainerConn(Socket dest, LoadBalancer loadBalancer, String name) {
        super(dest);
        this.loadBalancer = loadBalancer;
        this.name = name;
    }

    public FileMgrContainerConn(Connection c, LoadBalancer loadBalancer, String name) {
        super(c);
        this.loadBalancer = loadBalancer;
        this.name = name;
    }

    @Override
    public void handlePacket(Packet p) {

        HashMap<String, Object> mapData;
        switch (p.getRequestType()) {
        case DEBUG:
            logger.log(Level.INFO, "DEBUG: received packet");
            break;
        case DISCONNECT:
            logger.log(Level.INFO, "file server " + this.name + " disconnected");
            break;

        case CLIENT_TASK_FAILED:
            DataWithUsername data = (DataWithUsername) p.data;
            DataWithID dataWithID = (DataWithID) data.data;
            String username = data.username;

            for (ClientConn cli : this.loadBalancer.connections) if (cli.username.equals(username)) cli.sendTaskFail((String) dataWithID.data, dataWithID.ID);
            break;

        case CLIENT_TASK_RESPONSE:
            data = (DataWithUsername) p.data;
            dataWithID = (DataWithID) data.data;
            username = data.username;

            for (ClientConn cli : this.loadBalancer.connections) if (cli.username.equals(username)) cli.sendResponse(dataWithID.data, dataWithID.ID);
            break;

        case ASSIGN_ID:
            break;
        case DOWNLOAD_FILE:
            break;
        case IDENTIFY:
            break;
        case INVALID_RESPONSE:
            break;
        case NULL:
            break;

        case TASK_RESPONSE:
            loadBalancer.handleTaskResponse((DataWithID) p.data);

            break;
        case SQL_ADD_USER_FILE:
            try {
                mapData = (HashMap) p.data;
                username = (String) mapData.get("username");
                String serverFilePath = (String) mapData.get("serverFilePath");
                String userDisplayPath = (String) mapData.get("userDisplayPath");
                SecretKey secretKey = (SecretKey) mapData.get("secretKey");

                this.loadBalancer.db.addFile(username, serverFilePath, userDisplayPath, secretKey);

            }

            catch (Exception e) {
            }
            break;

        case CLIENT_UPDATE_FILES:
            username = (String) p.data;
            for (ClientConn cli : this.loadBalancer.connections) if (cli.username.equals(username)) cli.sendData(new Packet(null, PacketType.CLIENT_UPDATE_FILES));
            break;
        default:
            break;

        }

    }

}
