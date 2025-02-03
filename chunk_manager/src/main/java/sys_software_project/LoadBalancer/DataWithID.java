package sys_software_project.LoadBalancer;

import java.io.Serializable;

public class DataWithID implements Serializable {
    public Object data;
    public int ID;

    public DataWithID(Object data, int id) {
        this.data = data;
        this.ID = id;
    }
}
