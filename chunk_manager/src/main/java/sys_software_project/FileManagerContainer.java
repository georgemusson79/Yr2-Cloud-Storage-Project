package sys_software_project;

import java.io.IOException;
import java.net.Socket;

import sys_software_project.LoadBalancer.ConnectsToLoadBalancer;
import sys_software_project.LoadBalancer.LoadBalancerConn;
import sys_software_project.LoadBalancer.Packet;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private Socket socket;
    private LoadBalancerConn LoadBalancer;
    public int ID;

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

}
