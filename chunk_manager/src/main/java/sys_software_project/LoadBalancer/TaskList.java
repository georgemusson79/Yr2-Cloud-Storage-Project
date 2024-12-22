package sys_software_project.LoadBalancer;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;

import sys_software_project.client.Status;
import sys_software_project.tasks.Task;

public class TaskList implements Runnable {
    private Task currentRunningTask = null;
    private ArrayList<Task> tasks = new ArrayList<>();
    private TaskListener listener;

    private boolean async = true;

    public void sendResponse(DataWithID data) {
        int taskToUpdate = data.ID;
        Object rawData = data.data;
        Task t = this.getTask(taskToUpdate);
        if (t != null)
            t.sendResponse(rawData);
        else
            throw new ArrayIndexOutOfBoundsException("task not found");
    }

    public synchronized void addTask(Task t) {
        boolean isEmpty = tasks.isEmpty();
        t.taskID = tasks.size();
        tasks.add(t);

        if (isEmpty) new Thread(this).start();

    }

    public Task getTask(int index) {
        return tasks.get(index);
    }

    TaskList() {

    }

    TaskList(boolean async) {
        this.async = async;
    }

    public void doNextTask() throws InterruptedException {
        if (!tasks.isEmpty()) {
            // TODO: add multiple ways of getting next task, currently only fcfs
            this.currentRunningTask = tasks.get(0);
            if (this.async) this.listener = new TaskListener(this, currentRunningTask);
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
            this.tasks.remove(currentRunningTask);
            this.currentRunningTask = null;
        }

        System.out.println("all tasks done");

    }
}

class TaskListener implements PropertyChangeListener {
    private TaskList taskList;
    private Task task;

    TaskListener(TaskList taskList, Task task) {
        this.taskList = taskList;
        this.task = task;
        this.task.addListener(this);

    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        System.out.println("change:" + evt.getNewValue());
    }
}