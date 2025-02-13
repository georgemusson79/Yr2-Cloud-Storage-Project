package sys_software_project.tasks;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import sys_software_project.GlobalLogger;
import sys_software_project.client.Status;

public abstract class Task extends Thread {

    public boolean forceRunAsync = false;

    public long timeCreated;
    public long timeToComplete;

    public int taskID;
    private Status status = Status.NOT_STARTED;
    public PropertyChangeSupport support = new PropertyChangeSupport(this);

    protected CompletableFuture<Object> response = new CompletableFuture<>();

    // if true this.setStatus(COMPLETE) must be called when the task is finished
    protected boolean explicitySignalTaskComplete = false;
    public double value;

    public void sendFail(String msg) {
        GlobalLogger.logger.log(Level.WARNING, "Task failed: " + msg);
        this.setStatus(Status.COMPLETE);
    }

    public abstract void sendResponse(Object data);

    public synchronized void pauseTask() throws InterruptedException {
        State s = this.getState();
        if (s == State.RUNNABLE || s == State.NEW) {
            this.setStatus(Status.WAITING);
            this.wait();
        }
    }

    protected void completeResponse(Object response) {
        if (this.getStatus() != Status.WAITING) return;
        this.setStatus(Status.PROCESSING);
        this.response.complete(response);
    }

    protected Object awaitResponse() {
        this.setStatus(Status.WAITING);
        try {
            Object res = this.response.get();
            this.response = new CompletableFuture<>();
            return res;
        }
        catch (InterruptedException | ExecutionException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
        return null;
    }

    public void addListener(PropertyChangeListener listener) {
        this.support.addPropertyChangeListener(listener);
    }

    public synchronized void setStatus(Status status) {
        Status oldStatus = this.status;
        this.status = status;
        this.support.firePropertyChange("status", oldStatus, status);
    }

    public synchronized Status getStatus() {
        return this.status;
    }

    public synchronized void resumeTask() {
        if (this.getState() == State.WAITING) {
            this.notify();
        }
    }

    public Task() {
        this.timeCreated = System.currentTimeMillis();
    }

    public void run() {
        this.doTask();
        if (!this.explicitySignalTaskComplete) this.setStatus(Status.COMPLETE);
    }

    public abstract void doTask();

    public void begin(boolean async) throws InterruptedException {
        this.setStatus(Status.PROCESSING);
        if (async)
            this.start();
        else
            this.doTask();

    }
}
