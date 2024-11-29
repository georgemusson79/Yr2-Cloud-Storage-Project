package sys_software_project.server;

import java.io.Serializable;

public class Packet implements Serializable {

    private final String requestType;
    public byte[] data;

    public Packet(byte[] data, String requestType) {
        this.requestType = requestType;
        this.data = data;
    }

    public int getSize() {
        return this.data.length;
    }

    public String getRequestType() {
        return this.requestType;
    }

}
