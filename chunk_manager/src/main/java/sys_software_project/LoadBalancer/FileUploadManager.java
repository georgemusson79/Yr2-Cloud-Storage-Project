package sys_software_project.LoadBalancer;

public class FileUploadManager {
    int numFilesUploaded = 0;
    int numFilesToUpload;
    int userID;

    FileUploadManager(int numFilesToUpload, int numFilesToUploaded, int userID) {
        this.numFilesToUpload = numFilesToUpload;
        this.numFilesUploaded = numFilesToUploaded;
        this.userID = userID;
    } 
}
