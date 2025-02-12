package sys_software_project.client;

import java.io.Serializable;

public class UserFile implements Serializable {
    public String name;
    public int size = 0;
    public boolean isOwner = false;
    public boolean canWrite = false;
    public boolean canRead = false;
    public String owner = "";

    public UserFile(boolean isOwner, boolean canWrite, boolean canRead, String name, String owner) {
        this.owner = owner;
        this.isOwner = isOwner;
        this.canWrite = canWrite;
        this.canRead = canRead;
        this.name = name;
    }

    public UserFile(String fileOwner, String userFilePath) {
        this.owner = fileOwner;
        this.name = userFilePath;
    }
}
