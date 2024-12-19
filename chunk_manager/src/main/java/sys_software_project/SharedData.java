package sys_software_project;

import java.io.IOException;
import java.io.Serializable;

public class SharedData implements Serializable {
    protected Object obj;
    protected boolean valueChanged = false;

    public synchronized Object get() {
        return this.obj;
    }

    public SharedData(Object obj) {
        this.set(obj);
    }

    public synchronized void set(Object o) {
        this.obj = o;
        valueChanged = true;
        notify();
    }

    public synchronized Object waitForUpdate() throws InterruptedException {
        valueChanged = false;
        while (!valueChanged) {
            wait();
        }
        valueChanged = false;
        return this.obj;
    }
}