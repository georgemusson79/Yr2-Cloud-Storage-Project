package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.crypto.SecretKey;

import sys_software_project.GlobalLogger;
import sys_software_project.Misc;
import sys_software_project.PacketType;

//handles all data recieved by the load balancer from the file managers

public class FileMgrContainerConn extends Connection {

    public static void main(String[] args) throws IOException, InterruptedException {

        String name = Misc.generateRandomString(16);
        String storageDir = "./Storage";
        String targetIP = "localhost";
        int targetPort = 50;
        if (args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                if (args[i].equals("-ip") && i + 1 < args.length) {
                    targetIP = args[i + 1];
                }
                else if (args[i].equals("-port") && i + 1 < args.length) {
                    try {
                        targetPort = Integer.parseInt(args[i + 1]);
                    }
                    catch (NumberFormatException e) {
                        GlobalLogger.logger.log(Level.WARNING, "Invalid port number, using default port 50");
                    }
                }

                else if (args[i].equals("-name") && i + 1 < args.length) {
                    try {
                        name = args[i + 1];
                    }
                    catch (NumberFormatException e) {
                        GlobalLogger.logger.log(Level.WARNING, "Invalid name, using random name");
                    }
                }

                else if (args[i].equals("-storageDir") && i + 1 < args.length) {
                    try {
                        storageDir = args[i + 1];
                    }
                    catch (NumberFormatException e) {
                        GlobalLogger.logger.log(Level.WARNING, "Invalid storage directory, using default directory");
                    }
                }
            }
        }

        // file containers cannot start at exactly the same time as each other
        Thread.sleep((long) (1000 + Math.random() * 1000));

        FileManagerContainer c2 = new FileManagerContainer(targetIP, targetPort, name, SchedulingMethod.SHORTEST_JOB_FIRST, SchedulingMethod.FCFS, TrafficLoad.LOW, storageDir);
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
            GlobalLogger.logger.log(Level.INFO, "DEBUG: received packet");
            break;
        case DISCONNECT:
            GlobalLogger.logger.log(Level.INFO, "file server " + this.name + " disconnected");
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
