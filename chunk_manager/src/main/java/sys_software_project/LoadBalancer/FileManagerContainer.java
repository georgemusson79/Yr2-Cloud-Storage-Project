package sys_software_project.LoadBalancer;

import java.io.File;
import java.io.IOException;
import java.net.Socket;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.PriorityQueue;
import java.util.Random;
import sys_software_project.Chunk;
import sys_software_project.ClientType;
import sys_software_project.GlobalLogger;
import sys_software_project.PacketType;
import sys_software_project.client.UserFile;

public class FileManagerContainer implements ConnectsToLoadBalancer {

    private long timeOfLastTaskStarted = -1;

    private Socket socket;
    private LoadBalancerConn LoadBalancer;
    public String containerName = "temp";

    public PriorityQueue<UploadTask> uploadQueue = new PriorityQueue<>();
    public PriorityQueue<DownloadTask> downloadQueue = new PriorityQueue<>();

    // set to true to simulate wait time in the file manager instead of the load
    // balancer
    public boolean waitInFileMgr = false;

    public int ID;

    private String storageDirectory = "./Storage";

    private TrafficLoad trafficLoad;

    private UploadTask getNextUploadTask() {
        return (UploadTask) uploadQueue.poll();
    }

    private DownloadTask getNextDownloadTask() {
        return downloadQueue.poll();
    }

    private <T extends TransferTask> PriorityQueue<T> setQueueMethod(PriorityQueue<T> queue, SchedulingMethod method) {
        T[] contents = queue.toArray((T[]) new TransferTask[0]);
        PriorityQueue<T> newQueue;

        switch (method) {
        case FCFS:
            newQueue = new PriorityQueue<>(new Comparator<TransferTask>() {
                @Override
                public int compare(TransferTask o1, TransferTask o2) {
                    return (int) (o1.creationTime - o2.creationTime);
                }
            });
            break;

        case SHORTEST_JOB_FIRST:
            newQueue = new PriorityQueue<>(new Comparator<TransferTask>() {
                @Override
                public int compare(TransferTask o1, TransferTask o2) {
                    if (o1 == null) return -1;
                    if (o2 == null) return 1;
                    return o1.getTimeToComplete() - o2.getTimeToComplete();
                }
            });
            break;

        case ROUND_ROBIN:
            throw new IllegalArgumentException("Round robin scheduling not supported for file manager containers");

        default:
            throw new IllegalArgumentException("Invalid scheduling method");
        }

        for (T t : contents) {
            newQueue.add(t);
        }
        return newQueue;
    }

    public void setUploadingMethod(SchedulingMethod method) {
        this.uploadQueue = setQueueMethod(uploadQueue, method);
    }

    public void setDownloadingMethod(SchedulingMethod method) {
        this.downloadQueue = setQueueMethod(downloadQueue, method);
    }

    public void init(String ip, int port, String name, SchedulingMethod uploadSchedulingMethod, SchedulingMethod downloadSchedulingMethod, TrafficLoad baseTrafficLoad, String storageDir) throws IOException {
        this.trafficLoad = baseTrafficLoad;
        this.setUploadingMethod(uploadSchedulingMethod);
        this.setDownloadingMethod(downloadSchedulingMethod);

        this.containerName = name;
        this.storageDirectory = storageDir;
        if (!new File(this.storageDirectory).exists()) {
            new File(this.storageDirectory).mkdir();
        }
        this.storageDirectory += "/" + this.containerName;
        this.socket = new Socket(ip, port);
        HashMap<String, Object> data = new HashMap<>();
        data.put("kind", ClientType.FILE_MANAGER);
        data.put("name", this.containerName);
        Packet p = new Packet(data, PacketType.IDENTIFY);
        this.LoadBalancer = new LoadBalancerConn(this.socket, this);
        this.LoadBalancer.start();
        this.LoadBalancer.sendData(p);
        System.out.println("File manager container started");
    }

    public FileManagerContainer(String ip, int port, String name, SchedulingMethod uploadSchedulingMethod, SchedulingMethod downloadSchedulingMethod, TrafficLoad baseTrafficLoad, String storageDir) throws IOException {
        this.init(ip, port, name, uploadSchedulingMethod, downloadSchedulingMethod, baseTrafficLoad, storageDir);
    }

    public FileManagerContainer(String ip, int port, SchedulingMethod uploadSchedulingMethod, SchedulingMethod downloadSchedulingMethod, TrafficLoad baseTrafficLoad, String storageDir) throws IOException {
        this.init(ip, port, this.containerName, uploadSchedulingMethod, downloadSchedulingMethod, baseTrafficLoad, storageDir);
    }

    @Override
    public ClientType getClientType() {
        return ClientType.FILE_MANAGER;
    }

    public void downloadFileChunk(String username, String filepath, int taskID) {
        try {
            GlobalLogger.logger.info(this.containerName + " Downloading file chunk: " + filepath);
            Chunk c = Chunk.getFileAsChunk(filepath);
            GlobalLogger.logger.info("Found file chunk " + c.index + " for " + c.fileName);

            LoadBalancer.sendData(new Packet(new DataWithID(c, taskID), PacketType.TASK_RESPONSE));
        }
        catch (IOException | ClassNotFoundException e) {
            GlobalLogger.logger.severe("Unable to find file " + filepath);
            LoadBalancer.sendData(new Packet(new DataWithID(null, taskID), PacketType.TASK_RESPONSE));
        }

    }

    public void manageUploadQueue() throws IOException {
        while (this.uploadQueue.size() > 0) {
            UploadTask task = this.getNextUploadTask();
            this.timeOfLastTaskStarted = System.currentTimeMillis();
            if (task != null) {
                try {
                    GlobalLogger.logger.info("Sleeping for " + task.randomExtraTimeToComplete);
                    Thread.sleep(task.randomExtraTimeToComplete);
                }
                catch (InterruptedException e) {
                }
                this.uploadFileChunk(task.chunk, task.clientUsername);
            }
        }
    }

    public boolean deleteFile(String owner, String filename) {
        GlobalLogger.logger.info("delete file " + filename + " for " + owner);
        String filedir = this.storageDirectory + "/" + owner + "/" + filename;
        File directory = new File(filedir);
        if (directory.exists()) {
            File[] files = directory.listFiles();
            for (File f : files) {
                if (!f.delete()) {
                    GlobalLogger.logger.warning("Failed to delete file " + f.getName());
                    return false;
                }
            }
            return directory.delete();
        }
        GlobalLogger.logger.warning("Failed to delete file " + filename);
        return false;

    }

    public void manageDownloadQueue() {
        while (this.downloadQueue.size() > 0) {
            DownloadTask task = this.getNextDownloadTask();
            this.timeOfLastTaskStarted = System.currentTimeMillis();
            if (task != null) {
                try {
                    GlobalLogger.logger.info("Sleeping for " + task.randomExtraTimeToComplete);
                    Thread.sleep(task.randomExtraTimeToComplete);
                }
                catch (InterruptedException e) {
                }
                this.downloadFileChunk(task.clientUsername, task.filename, task.clientTaskID);

            }
        }
    }

    public void queueUpload(Chunk chunk, String username) throws IOException {
        int randomExtraTime = this.getRandomWaitTime();
        UploadTask task = new UploadTask(chunk, randomExtraTime, username);
        this.uploadQueue.add(task);
        if (this.uploadQueue.size() == 1) {
            new Thread(() -> {
                try {
                    this.manageUploadQueue();
                }
                catch (IOException e) {

                    e.printStackTrace();
                }
            }).start();
        }
    }

    public void setTrafficLoad(TrafficLoad load) {
        GlobalLogger.logger.info(containerName + " traffic load set to " + load);
        this.trafficLoad = load;
    }

    // generate a random time in ms to add to the task completion time depending on
    // simulated
    // traffic load
    public int getRandomWaitTime() {
        Random rand = new Random();
        int randomExtraTime = 0;
        if (!this.waitInFileMgr) {
            return 0;
        }
        switch (this.trafficLoad) {
        case LOW:
            randomExtraTime = rand.nextInt(0, 1000);
            break;
        case MEDIUM:
            randomExtraTime = rand.nextInt(1000, 2500);
            break;
        case HIGH:
            randomExtraTime = rand.nextInt(2500, 5000);
            break;
        }

        return randomExtraTime;
    }

    public void queueDownload(String filename, int clientTaskID, String clientUsername) {

        int randomExtraTime = this.getRandomWaitTime();
        DownloadTask task = new DownloadTask(filename, clientTaskID, randomExtraTime, clientUsername);
        this.downloadQueue.add(task);
        if (this.downloadQueue.size() == 1) {
            new Thread(() -> {
                this.manageDownloadQueue();
            }).start();
        }
    }

    // secret key only needs to be sent on first file chunk upload
    public void uploadFileChunk(Chunk chunk, String username) throws IOException {

        String filedir = this.storageDirectory + "/" + username + "/" + chunk.fileName + "/";
        try {
            if (chunk.index == 0) {
                HashMap<String, Object> data = new HashMap<>();
                data.put("serverFilePath", this.containerName + "/" + filedir + chunk.fileName + "0.chunk");
                data.put("userDisplayPath", chunk.fileName);
                data.put("username", username);
                data.put("secretKey", chunk.key);
                data.put("fileSize", chunk.data.length * chunk.totalChunks);
                this.LoadBalancer.sendData(new Packet(data, PacketType.SQL_ADD_USER_FILE));
            }

            GlobalLogger.logger.info("Uploading chunk for " + chunk.fileName);
            chunk.ownername = username;
            chunk.writeChunk(filedir);

            if (chunk.index == chunk.totalChunks - 1) {
                GlobalLogger.logger.info(chunk.fileName + " fully uploaded");
                this.LoadBalancer.sendData(new Packet(username, PacketType.CLIENT_UPDATE_FILES));
            }

        }

        catch (Exception e) {
            GlobalLogger.logger.severe("Error during file upload: " + e.getMessage());
            e.printStackTrace();
        }

    }

    public long calculateTotalDownloadTime() {
        long total = 0;
        for (DownloadTask t : this.downloadQueue) {
            total += t.getTimeToComplete();
        }
        return total;
    }

    public long calculateTotalUploadTime() {
        long total = 0;
        for (UploadTask t : this.uploadQueue) {
            total += t.getTimeToComplete();
        }
        return total;
    }

    public FileContainerStatus getStatus() {
        return new FileContainerStatus(this.containerName, this.uploadQueue.size(), this.downloadQueue.size(), this.calculateTotalUploadTime(), this.calculateTotalDownloadTime(), this.timeOfLastTaskStarted);
    }

    public FileHeader[] getAllFiles() {
        File dir = new File(this.storageDirectory);

        if (!dir.exists()) {
            return new FileHeader[0];
        }

        File[] users = dir.listFiles();
        ArrayList<FileHeader> files = new ArrayList<>();

        if (users == null) {
            return new FileHeader[0];
        }

        for (File user : users) {
            File[] userFiles = user.listFiles();
            for (File f : userFiles) {
                try {
                    if (f.isDirectory() && Files.list(f.toPath()).count() > 0) {
                        Chunk first;
                        String fPath = f.getAbsolutePath() + "/" + f.getName() + "0.chunk";
                        fPath = fPath.replace('\\', '/');
                        first = Chunk.getFileAsChunk(fPath);
                        FileHeader fh = new FileHeader(first.key, this.containerName + "/" + fPath, first.ownername, first.fileName);
                        files.add(fh);
                    }
                }
                catch (ClassNotFoundException | IOException e) {
                    e.printStackTrace();
                }

            }
        }

        return files.toArray(new FileHeader[0]);
    }

}
