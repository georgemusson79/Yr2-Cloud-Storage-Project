package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;
import java.sql.SQLException;
import java.util.HashMap;

import javax.crypto.SecretKey;

//handles all data recieved by the load balancer from the file managers

public class FileMgrContainerConn extends Connection {

    public static void main(String[] args) throws IOException, InterruptedException {
        Thread.sleep(1000);
        FileManagerContainer c2 = new FileManagerContainer("localhost", 50);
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
        case ACCEPT:
            break;
        case ALLOCATE_SPACE:
            break;
        case ASSIGN_ID:
            break;
        case DISCONNECT:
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
            loadBalancer.handleTaskResponse((DataWithID) p.data);
            break;
        case SQL_ADD_USER_FILE:
            mapData = (HashMap) p.data;
            String username = (String) mapData.get("username");
            String serverFilePath = (String) mapData.get("serverFilePath");
            String userDisplayPath = (String) mapData.get("userDisplayPath");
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
