package sys_software_project.client;

public class FileUploadRequest {
    public String userID;
    public String userDirectory;
    public int fileSz;

    FileUploadRequest(String userID, String userDirectory, int fileSz) {
        this.userDirectory = userDirectory;
        this.userID = userID;
        this.fileSz = fileSz;
    }
}
