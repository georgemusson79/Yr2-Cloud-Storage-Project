package sys_software_project.LoadBalancer;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import sys_software_project.client.Status;
import sys_software_project.tasks.Task;

public class TaskList implements Runnable {
    private static final Logger logger = Logger.getLogger(TaskList.class.getName());
    private Task currentRunningTask = null;
    private ArrayList<Task> tasks = new ArrayList<>();
    int tasksCount = 0;

    private boolean async = true;
    private LoadBalancer loadBalancer = null;

    public synchronized void sendFail(DataWithID data) {
        int taskToUpdate = data.ID;
        String msg = (String) data.data;
        Task t = this.getTask(taskToUpdate);
        if (t != null)
            t.sendFail((String) msg);
        else
            logger.log(Level.WARNING, "task not found");
    }

    public void sendResponse(DataWithID data) {
        int taskToUpdate = data.ID;
        Object rawData = data.data;
        Task t = this.getTask(taskToUpdate);
        if (t != null)
            t.sendResponse(rawData);
        else
            logger.log(Level.WARNING, "task not found when sending response");
    }

    public synchronized void addTask(Task t) {

        if (this.loadBalancer != null) {

            // apply simulated delay to task based on simulated load balancer traffic
            t.timeToComplete = this.loadBalancer.getRandomWaitTime();
        }

        boolean isEmpty = tasks.isEmpty();

        tasks.add(t);

        if (isEmpty) new Thread(this).start();

    }

    public synchronized void removeCurrentTask() {
        // TODO: fix error when uploading file after login
        synchronized (this) {
            if (this.currentRunningTask == null) return;
            this.tasks.remove(this.currentRunningTask);
            // this.tasksCount--;
            this.currentRunningTask = null;
        }
    }

    public Task getTask(int index) {
        try {
            return tasks.get(index);
        }
        catch (IndexOutOfBoundsException e) {
            return null;
        }
    }

    TaskList() {

    }

    TaskList(boolean async) {
        this.async = async;
    }

    public TaskList(LoadBalancer loadBalancer) {
        this.loadBalancer = loadBalancer;
    }

    public synchronized void doNextTask() throws InterruptedException {
        if (!tasks.isEmpty()) {
            // TODO: add multiple ways of getting next task, currently only fcfs

            this.currentRunningTask = this.tasks.get(0);

            // simulate traffic by waiting timeToComplete milliseconds before starting the
            // task
            if (this.currentRunningTask.timeToComplete != 0) {
                logger.log(Level.INFO, "waiting for " + this.currentRunningTask.timeToComplete + "ms");
                Thread.sleep(this.currentRunningTask.timeToComplete);
            }

            this.currentRunningTask.taskID = 0;
            if (this.async) new TaskListener(this, currentRunningTask);
            this.currentRunningTask.begin(this.async);
        }
    }

    public void run() {
        while (!tasks.isEmpty()) {
            try {
                this.doNextTask();
            }
            catch (InterruptedException e) {
                // TODO Auto-generated catch block
                e.printStackTrace();
            }
            if (this.async) {
                while (this.currentRunningTask.getStatus() != Status.COMPLETE) {

                }
            }

            this.removeCurrentTask();
        }

        logger.log(Level.INFO, "all tasks done");

    }
}

class TaskListener implements PropertyChangeListener {
    private static final Logger logger = Logger.getLogger(TaskListener.class.getName());
    private Task task;

    TaskListener(TaskList taskList, Task task) {
        this.task = task;
        this.task.addListener(this);

    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        logger.log(Level.INFO, "change: " + evt.getNewValue());
    }
}