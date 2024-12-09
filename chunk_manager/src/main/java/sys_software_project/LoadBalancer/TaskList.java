package sys_software_project.LoadBalancer;

import java.util.ArrayList;


import sys_software_project.tasks.Task;

public class TaskList {
    private ArrayList<Task> tasks = new ArrayList<>();

    public void addTask(Task t) {
        t.taskID = tasks.size();
        tasks.add(t);
    }

    public Task getTask(int index) {
        return tasks.get(index);
    } 
}
