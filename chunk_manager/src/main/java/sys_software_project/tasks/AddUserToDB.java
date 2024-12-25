package sys_software_project.tasks;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;

import sys_software_project.PacketType;
import sys_software_project.LoadBalancer.Connection;
import sys_software_project.LoadBalancer.DataWithID;
import sys_software_project.LoadBalancer.Packet;
import sys_software_project.SQL.DataType;
import sys_software_project.SQL.Database;
import sys_software_project.client.Status;

public class AddUserToDB extends Task {

    private Database database;
    private String username;
    private String password;
    private boolean isAdmin;
    private Connection responseReciever;
    private int clientTaskID;

    @Override
    public void sendResponse(Object data) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'sendResponse'");
    }

    public AddUserToDB(Database db, String username, String password, boolean isAdmin, Connection responseReciever, int clientTaskID) {
        this.database = db;
        this.username = username.substring(0, Math.min(username.length(), 40));
        this.responseReciever = responseReciever;

        // limit password to 40 chars
        this.password = password;
        this.isAdmin = isAdmin;
        this.clientTaskID = clientTaskID;

    }

    @Override
    public void doTask() {
        MessageDigest md;

        boolean success = false;
        try {
            md = MessageDigest.getInstance("SHA-256");

            SecureRandom sr = new SecureRandom();
            String charSet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
            StringBuilder salt = new StringBuilder();

            // generate random char salt
            for (int i = 0; i < 16; i++) {
                int index = sr.nextInt(charSet.length());
                char ch = charSet.charAt(index);
                salt.append(ch);
            }

            String passAndSalt = password + salt.toString();

            byte[] passwordBytes = passAndSalt.getBytes();
            String hash = Base64.getEncoder().encodeToString(md.digest(passwordBytes));

            success = this.database.addUser(username, hash, salt.toString(), this.isAdmin);

        }
        catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
        }

        if (this.responseReciever != null) this.responseReciever.sendData(new Packet(new DataWithID(success, taskID), PacketType.TASK_RESPONSE));
        this.setStatus(Status.COMPLETE);
    }

}
