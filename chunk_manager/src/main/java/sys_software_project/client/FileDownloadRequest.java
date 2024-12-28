package sys_software_project.client;

import java.io.Serializable;

public class FileDownloadRequest implements Serializable {
    public String userFilePath;
    public String username;

    public FileDownloadRequest(String username, String userFilePath) {
        this.username = username;
        this.userFilePath = userFilePath;
    }
}
