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
            System.out.println(new String(db.fetchLastLogin().first + " " + db.fetchLastLogin().second));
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

    private Connection db;

    public LocalDB() throws SQLException {
        String url = "jdbc:sqlite:client.db";
        db = DriverManager.getConnection(url);

        String createTable = "CREATE TABLE IF NOT EXISTS User (username TEXT, password TEXT)";
        PreparedStatement statement = db.prepareStatement(createTable);
        statement.execute();

    }
}
