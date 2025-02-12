package sys_software_project.LoadBalancer;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.Semaphore;
import java.util.logging.Level;
import java.util.logging.Logger;

import sys_software_project.GlobalLogger;
import sys_software_project.client.Status;
import sys_software_project.tasks.Task;

public class TaskList implements Runnable {

    private ArrayList<Task> tasks = new ArrayList<>();
    int tasksCount = 0;

    SchedulingMethod schedulingMethod = SchedulingMethod.FCFS;

    private boolean async = true;
    private LoadBalancer loadBalancer = null;
    private Task currentRunningTask;

    public synchronized void sendFail(DataWithID data) {
        int taskToUpdate = data.ID;
        String msg = (String) data.data;
        Task t = this.getTask(taskToUpdate);
        if (t != null)
            t.sendFail((String) msg);
        else
            GlobalLogger.logger.log(Level.WARNING, "task not found");
    }

    public void sendResponse(DataWithID data) {
        int taskToUpdate = data.ID;
        Object rawData = data.data;
        Task t = this.getTask(taskToUpdate);
        if (t != null)
            t.sendResponse(rawData);
        else
            GlobalLogger.logger.log(Level.WARNING, "task not found when sending response");
    }

    public synchronized void addTask(Task t) {

        if (this.loadBalancer != null) {

            // apply simulated delay to task based on simulated load balancer traffic
            t.timeToComplete = this.loadBalancer.getRandomWaitTime();
            // assign random priority to task
            t.value = Math.random() * 100;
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
            switch (this.schedulingMethod) {
            case FCFS:
                this.currentRunningTask = this.tasks.get(0);
                break;
            case SHORTEST_JOB_FIRST:
                Task shortestJob = this.tasks.get(0);
                for (Task t : this.tasks) {
                    if (t.timeToComplete < shortestJob.timeToComplete) {
                        shortestJob = t;
                    }
                }
                this.currentRunningTask = shortestJob;
                break;

            case PRIORITY_SCHEDULING:
                Task highestPriority = this.tasks.get(0);
                for (Task t : this.tasks) {
                    if (t.value > highestPriority.value) {
                        highestPriority = t;
                    }
                }
                this.currentRunningTask = highestPriority;
                break;
            default:
                this.currentRunningTask = this.tasks.get(0);
                break;
            }

            // simulate traffic by waiting timeToComplete milliseconds before starting the
            // task
            if (this.currentRunningTask.timeToComplete != 0) {
                GlobalLogger.logger.log(Level.INFO, "waiting for " + this.currentRunningTask.timeToComplete + "ms");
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

        GlobalLogger.logger.log(Level.INFO, "all tasks done");

    }
}

class TaskListener implements PropertyChangeListener {

    private Task task;

    TaskListener(TaskList taskList, Task task) {
        this.task = task;
        this.task.addListener(this);

    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        GlobalLogger.logger.log(Level.INFO, "change: " + evt.getNewValue());
    }
}