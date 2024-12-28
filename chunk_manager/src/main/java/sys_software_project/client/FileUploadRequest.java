package sys_software_project.client;

import java.io.Serializable;

import javax.crypto.SecretKey;

public class FileUploadRequest implements Serializable {
    public String username;
    public int clientTaskID;
    public String userDirectory;
    public int fileSz;
    public SecretKey key;

    public FileUploadRequest(String username, String userDirectory, int fileSz, int clientTaskID, SecretKey key) {
        this.userDirectory = userDirectory;
        this.username = username;
        this.fileSz = fileSz;
        this.clientTaskID = clientTaskID;
        this.key = key;
    }
}
