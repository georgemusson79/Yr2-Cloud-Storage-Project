package sys_software_project.tasks;

import java.sql.SQLException;
import java.util.HashMap;

import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.ClientConn;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.SQL.Database;
import sys_software_project.client.Status;

public class TryLogin extends Task {

    private Database db;
    private String password;
    private String username;
    private ClientConn client;
    private int clientTaskID;

    public TryLogin(Database db, String username, String password, ClientConn client, int clientTaskID) {
        this.db = db;
        this.username = username;
        this.password = password;
        this.client = client;
        this.clientTaskID = clientTaskID;
    }

    @Override
    public void sendResponse(Object data) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'sendResponse'");
    }

    @Override
    public void doTask() {
        try {
            boolean res = this.db.getUser(username, password);

            boolean isAdmin = (res == true) ? this.db.getUserIsAdmin(username) : false;

            HashMap<String, Object> data = new HashMap<>();
            data.put("success", res);
            data.put("userIsAdmin", isAdmin);
            this.client.sendData(new Packet(new DataWithID(data, clientTaskID), PacketType.TASK_RESPONSE));
            if (res) this.client.username = username;
        }
        catch (SQLException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

}
