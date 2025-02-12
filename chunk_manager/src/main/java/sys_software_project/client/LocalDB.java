package sys_software_project.client;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import sys_software_project.SQL.Pair;

public class LocalDB {

    public static void main(String[] args) {
        try {
            Class.forName("org.sqlite.JDBC");

            LocalDB db = new LocalDB();

            db.setLogin("tmp2", "tmp2");
        }
        catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    public void setLogin(String username, String password) throws SQLException {
        String deleteData = "DELETE FROM User";
        PreparedStatement statement = db.prepareStatement(deleteData);
        statement.execute();

        String insert = "INSERT INTO User (username, password) VALUES (?, ?)";
        statement = db.prepareStatement(insert);
        statement.setString(1, username);
        statement.setString(2, password);
        statement.execute();
    }

    public Pair<String, String> fetchLastLogin() throws SQLException {
        String select = "SELECT * FROM User ORDER BY ROWID DESC LIMIT 1";

        PreparedStatement statement = db.prepareStatement(select);
        ResultSet rs = statement.executeQuery();
        if (rs.next()) {
            return new Pair(rs.getString("username"), rs.getString("password"));
        }
        else
            return new Pair(null, null);
    }

    public void storeOwnedFiles(String[] filenames) {
        String createTable = "CREATE TABLE IF NOT EXISTS OwnedFiles (filename TEXT)";
        try {
            PreparedStatement statement = db.prepareStatement(createTable);
            statement.execute();

            String deleteData = "DELETE FROM OwnedFiles";
            statement = db.prepareStatement(deleteData);
            statement.execute();

            String insert = "INSERT INTO OwnedFiles (filename) VALUES (?)";
            for (String filename : filenames) {
                statement = db.prepareStatement(insert);
                statement.setString(1, filename);
                statement.execute();
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void storeSharedFiles(UserFile[] filex) {
        String createTable = "CREATE TABLE IF NOT EXISTS SharedFiles (filename TEXT, owner TEXT)";
        try {
            PreparedStatement statement = db.prepareStatement(createTable);
            statement.execute();

            String deleteData = "DELETE FROM SharedFiles";
            statement = db.prepareStatement(deleteData);
            statement.execute();

            String insert = "INSERT INTO SharedFiles (filename, owner) VALUES (?, ?)";
            for (UserFile file : filex) {
                statement = db.prepareStatement(insert);
                statement.setString(1, file.name);
                statement.setString(2, file.owner);
                statement.execute();
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public String[] fetchOwnedFiles() {
        String select = "SELECT * FROM OwnedFiles";

        try {
            PreparedStatement statement = db.prepareStatement(select);
            ResultSet rs = statement.executeQuery();
            String[] files = new String[100];
            int i = 0;
            while (rs.next()) {
                files[i] = rs.getString("filename");
                i++;
            }
            return files;
        }
        catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public UserFile[] fetchSharedFiles() {
        String select = "SELECT * FROM SharedFiles";

        try {
            PreparedStatement statement = db.prepareStatement(select);
            ResultSet rs = statement.executeQuery();
            UserFile[] files = new UserFile[100];
            int i = 0;
            while (rs.next()) {
                files[i] = new UserFile(rs.getString("owner"), rs.getString("filename"));
                i++;
            }
            return files;
        }
        catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    private Connection db;

    public LocalDB() throws SQLException {
        String url = "jdbc:sqlite:client.db";
        db = DriverManager.getConnection(url);

        String createTable = "CREATE TABLE IF NOT EXISTS User (username TEXT, password TEXT)";
        PreparedStatement statement = db.prepareStatement(createTable);
        statement.execute();

    }
}
