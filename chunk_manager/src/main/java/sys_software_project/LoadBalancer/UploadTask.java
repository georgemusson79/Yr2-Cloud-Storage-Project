package sys_software_project.LoadBalancer;

import sys_software_project.Chunk;

public class UploadTask extends TransferTask {
    public Chunk chunk;

    public int getTimeToComplete() {
        return chunk.data.length + randomExtraTimeToComplete;
    }

    public UploadTask(Chunk chunk, int randomExtraTimeToComplete, String clientUsername) {
        super(randomExtraTimeToComplete, clientUsername);
        this.chunk = chunk;

    }
}
