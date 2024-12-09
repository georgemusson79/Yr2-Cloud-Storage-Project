package sys_software_project.tasks;

import java.util.ArrayList;

import sys_software_project.client.Status;

public abstract class Task extends Thread {
    public int taskID;
    public Status status = Status.NOT_STARTED;


    
    
    public abstract void sendResponse(Object data);

    public synchronized void pauseTask() throws InterruptedException {
        State s = this.getState();
        if (s == State.RUNNABLE || s==State.NEW) {
            this.wait();
        }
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
        this.doTask();
    }


    public abstract void doTask();

    public void begin(boolean async) {
        this.status = Status.PROCESSING;
        if (async) this.start();
        else this.doTask();
        
    }
}
