package sys_software_project.LoadBalancer;

import java.io.IOException;
import java.net.Socket;

import sys_software_project.ClientType;
import sys_software_project.PacketType;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private Socket socket;
    private LoadBalancerConn LoadBalancer;

    //TODO make ID persistent if the file container is shut down
    public int ID;

    //TODO assign these variables through a config file
    private long availableSpaceKB = 10000;
    private String storageDirectory = "C:\\Users\\george\\Documents\\comp sci\\year2\\sys softwarw labs\\file_container_storage";

    public FileManagerContainer(String ip, int port) throws IOException {
        this.socket = new Socket(ip, port);
        Packet p = new Packet(ClientType.FILE_MANAGER, PacketType.IDENTIFY);
        this.LoadBalancer = new LoadBalancerConn(this.socket, this);
        this.LoadBalancer.sendData(p);
        System.out.println("connected");

        this.LoadBalancer.start();
    }

    @Override
    public ClientType getClientType() {
        return ClientType.FILE_MANAGER;
    }

    public void allocateSpace(long kb, int taskID) {
        boolean success = false;
        if (this.availableSpaceKB - kb >= 0) {
            success = true;
            this.availableSpaceKB -= kb;
        }

        this.LoadBalancer.sendData(new Packet(new DataWithID(success, taskID), PacketType.TASK_RESPONSE));
        
    }

}
