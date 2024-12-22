package sys_software_project.LoadBalancer;

import sys_software_project.tasks.Task;

public class FileUpload extends Task {
    int numFilesUploaded = 0;
    int numFilesToUpload;
    int userID;

    FileUpload(int numFilesToUpload, int numFilesToUploaded, int userID) {
        this.userID = userID;
        this.numFilesToUpload = numFilesToUpload;
        this.numFilesUploaded = numFilesToUploaded;

        int i = 2;

    }

    @Override
    public void doTask() {
        // TODO Auto-generated method stub

    }

    @Override
    public void sendResponse(Object data) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'sendResponse'");
    }
}
