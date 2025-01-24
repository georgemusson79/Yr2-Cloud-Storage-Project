package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Random;

import javax.crypto.SecretKey;

import sys_software_project.Misc;

//handles all data recieved by the load balancer from the file managers

public class FileMgrContainerConn extends Connection {

    public static void main(String[] args) throws IOException, InterruptedException {
        // file containers cannot start at exactly the same time as each other
        Thread.sleep((long) (1000 + Math.random() * 1000));
        String randomName = Misc.generateRandomString(16);
        String ip = (args.length > 0) ? args[0] : "localhost";
        FileManagerContainer c2 = new FileManagerContainer(ip, 50, randomName);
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
            System.out.println("DEBUG: recieved packet");
            break;
        case DISCONNECT:
            System.out.println("file server " + this.name + " disconnected");
            break;
        case ACCEPT:
            break;
        case ALLOCATE_SPACE:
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
        case REJECT:
            break;
        case UPLOAD_FILE:
            break;
        case TASK_RESPONSE:
            if (p.data instanceof Boolean) {
                System.out.println("here");
            }
            loadBalancer.handleTaskResponse((DataWithID) p.data);

            break;
        case SQL_ADD_USER_FILE:
            mapData = (HashMap) p.data;
            String username = (String) mapData.get("username");
            String serverFilePath = (String) mapData.get("serverFilePath");
            String userDisplayPath = (String) mapData.get("userDisplayPath");
            long fileSizeKB = (long) mapData.get("fileSize");
            SecretKey secretKey = (SecretKey) mapData.get("secretKey");

            try {
                this.loadBalancer.db.addFile(username, serverFilePath, userDisplayPath, secretKey);
            }
            catch (SQLException e) {
                e.printStackTrace();
            }
        default:
            break;

        }

    }

}
