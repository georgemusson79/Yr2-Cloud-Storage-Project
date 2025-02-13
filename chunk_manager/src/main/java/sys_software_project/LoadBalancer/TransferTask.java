package sys_software_project.LoadBalancer;

import sys_software_project.Chunk;

public abstract class TransferTask {
    public int randomExtraTimeToComplete;
    public long creationTime;
    public String clientUsername;

    // used to determine which chunks should be fetched from a queue where they are
    // prioritised by time to complete
    public int getTimeToComplete() {

        return randomExtraTimeToComplete;
    }

    public TransferTask(int randomExtraTimeToComplete, String clientUsername) {
        this.clientUsername = clientUsername;
        this.randomExtraTimeToComplete = randomExtraTimeToComplete;
        this.creationTime = System.currentTimeMillis();
    }
}
