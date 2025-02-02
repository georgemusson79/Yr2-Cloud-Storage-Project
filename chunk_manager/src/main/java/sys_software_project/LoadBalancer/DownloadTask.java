package sys_software_project.LoadBalancer;

public class DownloadTask extends TransferTask {
    public String filename;
    public int clientTaskID;

    public DownloadTask(String filename, int clientTaskID, int randomExtraTimeToComplete, String clientUsername) {
        super(randomExtraTimeToComplete, clientUsername);
        this.filename = filename;
        this.clientTaskID = clientTaskID;
    }

}
