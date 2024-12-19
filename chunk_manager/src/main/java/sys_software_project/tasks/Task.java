package sys_software_project.tasks;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;

import sys_software_project.client.Status;

public abstract class Task extends Thread {
    public int taskID;
    private Status status = Status.NOT_STARTED;
    public PropertyChangeSupport support = new PropertyChangeSupport(this);

    public abstract void sendResponse(Object data);

    public synchronized void pauseTask() throws InterruptedException {
        State s = this.getState();
        if (s == State.RUNNABLE || s == State.NEW) {
            this.setStatus(Status.WAITING);
            this.wait();
        }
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
        State s = this.getState();
        if (this.getState() == State.WAITING) {
            this.notify();
        }
    }

    public Task() {
    }

    public void run() {
        try {
            this.doTask();
        } catch (InterruptedException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    public abstract void doTask() throws InterruptedException;

    public void begin(boolean async) throws InterruptedException {
        this.setStatus(Status.PROCESSING);
        if (async)
            this.start();
        else
            this.doTask();

    }
}
