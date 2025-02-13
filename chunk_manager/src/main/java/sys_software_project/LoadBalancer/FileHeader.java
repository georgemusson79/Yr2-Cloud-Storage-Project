package sys_software_project.LoadBalancer;

import java.io.Serializable;

import javax.crypto.SecretKey;

public class FileHeader implements Serializable {
    public SecretKey key;
    public String pathtoFirstChunk;
    public String ownername;
    public String fileName;

    public FileHeader(SecretKey key, String pathtoFirstChunk, String ownername, String fileName) {
        this.key = key;
        this.pathtoFirstChunk = pathtoFirstChunk;
        this.ownername = ownername;
        this.fileName = fileName;
    }

}
