package sys_software_project.client;

import java.io.Serializable;

public class FileUploadRequest implements Serializable {
    public int userID;
    public int clientTaskID;
    public String userDirectory;
    public int fileSz;

    public FileUploadRequest(int userID, String userDirectory, int fileSz, int clientTaskID) {
        this.userDirectory = userDirectory;
        this.userID = userID;
        this.fileSz = fileSz;
        this.clientTaskID = clientTaskID;
    }
}
