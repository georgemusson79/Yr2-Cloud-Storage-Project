package sys_software_project.LoadBalancer;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import sys_software_project.GlobalLogger;
import sys_software_project.client.Status;
import sys_software_project.tasks.Task;

public class TaskList implements Runnable {
    private ConcurrentLinkedQueue<Task> primaryQueue = new ConcurrentLinkedQueue<>();
    private ConcurrentLinkedQueue<Task> secondaryQueue = new ConcurrentLinkedQueue<>();
    private Lock queueLock = new ReentrantLock();
    private int tasksCount = 0;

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

        queueLock.lock();

        // if primary queue is full, add to secondary queue
        try {
            if (primaryQueue.size() > 20) {
                secondaryQueue.add(t);
            }
            else {
                primaryQueue.add(t);
            }
        }
        finally {
            queueLock.unlock();
        }

        // secondary queue and primary queue run asynchronously
        if (primaryQueue.size() == 1 || secondaryQueue.size() == 1) {
            new Thread(this::runPrimaryQueue).start();
            new Thread(this::runSecondaryQueue).start();
        }
    }

    private synchronized void removeCurrentTask() {
        queueLock.lock();
        try {
            if (this.currentRunningTask == null) return;

            // Remove from primary queue if it exists there
            if (!primaryQueue.remove(this.currentRunningTask)) {
                // If not in primary queue, remove from secondary queue
                secondaryQueue.remove(this.currentRunningTask);
            }

            this.currentRunningTask = null;
        }
        finally {
            queueLock.unlock();
        }
    }

    public Task getTask(int index) {
        queueLock.lock();
        try {
            if (index < primaryQueue.size()) {
                return (Task) primaryQueue.toArray()[index];
            }
            else {
                return (Task) secondaryQueue.toArray()[index - primaryQueue.size()];
            }
        }
        finally {
            queueLock.unlock();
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

    public synchronized void doNextTask(ConcurrentLinkedQueue<Task> queue) throws InterruptedException {
        queueLock.lock();
        try {
            if (!queue.isEmpty()) {
                switch (this.schedulingMethod) {
                case FCFS:
                    this.currentRunningTask = queue.peek();
                    break;
                case SHORTEST_JOB_FIRST:
                    Task shortestJob = queue.peek();
                    for (Task t : queue) {
                        if (t.timeToComplete < shortestJob.timeToComplete) {
                            shortestJob = t;
                        }
                    }
                    this.currentRunningTask = shortestJob;
                    break;
                case PRIORITY_SCHEDULING:
                    Task highestPriority = queue.peek();
                    for (Task t : queue) {
                        if (t.value > highestPriority.value) {
                            highestPriority = t;
                        }
                    }
                    this.currentRunningTask = highestPriority;
                    break;
                default:
                    this.currentRunningTask = queue.peek();
                    break;
                }

                if (this.currentRunningTask.timeToComplete != 0) {
                    GlobalLogger.logger.log(Level.INFO, "waiting for " + this.currentRunningTask.timeToComplete + "ms");
                    Thread.sleep(this.currentRunningTask.timeToComplete);
                }

                this.currentRunningTask.taskID = 0;
                if (this.async) new TaskListener(this, currentRunningTask);
                this.currentRunningTask.begin(this.async);
            }
        }
        finally {
            queueLock.unlock();
        }
    }

    public void runPrimaryQueue() {
        while (!primaryQueue.isEmpty()) {
            try {
                this.doNextTask(primaryQueue);
            }
            catch (InterruptedException e) {
                e.printStackTrace();
            }
            if (this.async) {
                while (this.currentRunningTask.getStatus() != Status.COMPLETE) {
                    // Wait for the current task to complete
                }
            }
            this.removeCurrentTask();
        }
        GlobalLogger.logger.log(Level.INFO, "all tasks in primary queue done");
    }

    public void runSecondaryQueue() {
        while (!secondaryQueue.isEmpty()) {
            try {
                this.doNextTask(secondaryQueue);
            }
            catch (InterruptedException e) {
                e.printStackTrace();
            }
            if (this.async) {
                while (this.currentRunningTask.getStatus() != Status.COMPLETE) {
                    // Wait for the current task to complete
                }
            }
            this.removeCurrentTask();
        }
        GlobalLogger.logger.log(Level.INFO, "all tasks in secondary queue done");
    }

    @Override
    public void run() {
        runPrimaryQueue();
        runSecondaryQueue();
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