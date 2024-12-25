package sys_software_project.LoadBalancer;

import java.net.Socket;
import java.util.HashMap;

import sys_software_project.Chunk;
import sys_software_project.PacketType;
import sys_software_project.client.FileUploadRequest;
import sys_software_project.client.Status;
import sys_software_project.tasks.FileUpload;
import sys_software_project.tasks.Task;

//link to the client that the load balancer holds

public class ClientConn extends Connection {
    public int userID;
    private LoadBalancer loadBalancer;
    private Task currentTask = null;

    public ClientConn(Socket dest, LoadBalancer loadBalancer) {
        super(dest);
        this.loadBalancer = loadBalancer;
    }

    @Override
    public void handlePacket(Packet p) {

        System.out.println(p.getRequestType());
        DataWithID dataWithID;
        int taskID;

        switch (p.getRequestType()) {
        case UPLOAD_FILE:
            try {
                FileUploadRequest req = (FileUploadRequest) p.data;
                this.loadBalancer.handleFileUploadRequest(req, this);
                System.out.println("done");
            }
            catch (ClassCastException e) {
                System.out.println("data is not of the correct type");
            }

            break;
        case UPLOAD_FILE_CHUNK:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            Chunk chunk = (Chunk) dataWithID.data;
            this.loadBalancer.handleFileChunkUpload(chunk, this, taskID);
            break;
        case DOWNLOAD_FILE:

            break;
        case ADD_USER:
            dataWithID = (DataWithID) p.data;
            taskID = (int) dataWithID.ID;
            HashMap<String, Object> dataHashMap = (HashMap) dataWithID.data;
            this.loadBalancer.addUser((String) dataHashMap.get("username"), (String) dataHashMap.get("password"), false, this, taskID);
            break;
        default:
            break;
        }
    }

    public ClientConn(Connection c, LoadBalancer loadBalancer) {
        super(c);
        this.loadBalancer = loadBalancer;
    }

    public boolean setTask(Task t) {
        if (this.currentTask == null || this.currentTask.getStatus() == Status.COMPLETE) {
            this.currentTask = t;
            return true;
        }

        return false;
    }

    public Task getTask() {
        return this.currentTask;
    }

}
