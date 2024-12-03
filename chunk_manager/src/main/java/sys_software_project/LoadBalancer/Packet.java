package sys_software_project.LoadBalancer;

import java.io.Serializable;

import sys_software_project.PacketType;

public class Packet implements Serializable {

    private final PacketType requestType;
    public Object data;
    int totalPacketNumbers = 1;
    int packetNumber = 1;

    public Packet(Object data, PacketType requestType, int packetNumber, int totalPacketNumbers) {
        this.requestType = requestType;
        this.data = data;
        this.totalPacketNumbers = totalPacketNumbers;
        this.packetNumber = packetNumber;

    }

    public Packet(Object data, PacketType requestType) {
        this.requestType = requestType;
        this.data = data;
    }

    public PacketType getRequestType() {
        return this.requestType;
    }

}
