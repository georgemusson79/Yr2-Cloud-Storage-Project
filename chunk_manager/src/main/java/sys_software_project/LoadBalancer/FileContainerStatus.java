package sys_software_project.LoadBalancer;

public class FileContainerStatus implements java.io.Serializable {
    String uniqueName;
    int numPendingUploads;
    int numPendingDownloads;
    long estimatedTimeToCompleteUploads;
    long estimatedTimeToCompleteDownloads;
    long timeOfLastTaskStarted;

    public FileContainerStatus(String uniqueName, int numPendingUploads, int numPendingDownloads, long estimatedTimeToCompleteUploads, long estimatedTimeToCompleteDownloads, long timeOfLastTaskStarted) {
        this.uniqueName = uniqueName;
        this.numPendingUploads = numPendingUploads;
        this.numPendingDownloads = numPendingDownloads;
        this.estimatedTimeToCompleteUploads = estimatedTimeToCompleteUploads;
        this.estimatedTimeToCompleteDownloads = estimatedTimeToCompleteDownloads;
        this.timeOfLastTaskStarted = timeOfLastTaskStarted;
    }

}
