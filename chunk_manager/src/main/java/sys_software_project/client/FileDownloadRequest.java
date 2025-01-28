package sys_software_project.client;

import java.io.Serializable;

public class FileDownloadRequest implements Serializable {
    public String userFilePath;
    public String username;
    public String fileOwner;

    public FileDownloadRequest(String username, String userFilePath, String fileOwner) {
        this.username = username;
        this.userFilePath = userFilePath;
        this.fileOwner = fileOwner;
    }
}
