package sys_software_project.SQL;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.logging.Logger;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import sys_software_project.GlobalLogger;
import sys_software_project.LoadBalancer.FileHeader;
import sys_software_project.client.UserFile;

public class Database {

    private Connection db;
    String userTable = "User";
    String userOwnedFilesTable = "OwnedFiles";
    String sharedFilesTable = "SharedFiles";

    ResultSet executeSQL(String SQL) throws SQLException {
        Statement stmt = db.createStatement();
        boolean hasResultSet = stmt.execute(SQL);
        if (hasResultSet)
            return stmt.getResultSet();
        else
            return null;

    }

    public void createProcs() throws SQLException {

    }

    private void bindValues(PreparedStatement stmt, List<Pair<DataType, Object>> typeAndValue, int startingPlaceholder) throws SQLException {
        for (int i = 0; i < typeAndValue.size(); i++) {
            Pair<DataType, Object> entry = typeAndValue.get(i);
            DataType dataType = entry.first;
            Object value = entry.second;

            switch (dataType) {
            case INT:
                stmt.setInt(startingPlaceholder + i + 1, (Integer) value);
                break;
            case TEXT:
                stmt.setString(startingPlaceholder + i + 1, (String) value);
                break;
            case BOOLEAN:
                stmt.setBoolean(startingPlaceholder + i + 1, (boolean) value);
                break;
            default:
                throw new IllegalArgumentException("Unsupported data type");
            }
        }
    }

    // insert a row into a table, returns false if the row already exists and
    // replaceIfExists is false or if the row could not be inserted
    public boolean insertInto(String tableName, List<Pair<DataType, Object>> typeAndValue, boolean replaceIfExists) throws SQLException {
        if (typeAndValue.size() == 0) return false;

        DatabaseMetaData metadata = this.db.getMetaData();
        ResultSet cols = metadata.getColumns(null, null, tableName, null);
        ArrayList<String> columns = new ArrayList<>();
        while (cols.next()) columns.add(cols.getString("COLUMN_NAME"));

        // Prepare placeholders for the VALUES part of the SQL query
        StringBuilder values = new StringBuilder("(");
        for (int i = 0; i < typeAndValue.size(); i++) {
            values.append("?");
            if (i != typeAndValue.size() - 1) {
                values.append(",");
            }
        }
        values.append(")");

        // Create the full SQL INSERT query
        String SQL = "INSERT INTO " + tableName + " VALUES" + values;
        String onduplicate = " ON DUPLICATE KEY UPDATE ";
        for (int i = 0; i < typeAndValue.size(); i++) {
            onduplicate += new String(columns.get(i) + "=?");
            if (i < typeAndValue.size() - 1) onduplicate += ",";
        }

        if (replaceIfExists) SQL += onduplicate;

        PreparedStatement stmt = this.db.prepareStatement(SQL);

        // Bind the values to the PreparedStatement
        this.bindValues(stmt, typeAndValue, 0);
        if (replaceIfExists) this.bindValues(stmt, typeAndValue, typeAndValue.size());

        int res = stmt.executeUpdate();
        return true;

    }

    void resetDB() throws SQLException {
        this.executeSQL("DROP TABLE IF EXISTS " + userOwnedFilesTable);
        this.executeSQL("DROP TABLE IF EXISTS " + userTable);

    }

    private String generateSalt(int sz) {
        SecureRandom sr = new SecureRandom();
        String charSet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder salt = new StringBuilder();

        // generate random char salt
        for (int i = 0; i < sz; i++) {
            int index = sr.nextInt(charSet.length());
            char ch = charSet.charAt(index);
            salt.append(ch);
        }

        return salt.toString();
    }

    private String hashString(String str) {
        MessageDigest md;
        try {
            md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = str.getBytes();
            String hash = Base64.getEncoder().encodeToString(md.digest(bytes));
            return hash;
        }
        catch (NoSuchAlgorithmException e) {
            return "";
        }

    }

    public boolean userIsAdmin(String username) {
        String sql = "SELECT * from User where username=? AND isAdmin=1";
        try {
            PreparedStatement stmt = this.db.prepareStatement(sql);
            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        }
        catch (SQLException e) {
            return false;
        }
    }

    public boolean addUser(String username, String password, boolean isAdmin) {

        String salt = generateSalt(16);
        String passAndSalt = password + salt;
        String hash = this.hashString(passAndSalt);

        List<Pair<DataType, Object>> args = List.of(new Pair<DataType, Object>(DataType.TEXT, username), new Pair<DataType, Object>(DataType.TEXT, hash), new Pair<DataType, Object>(DataType.TEXT, salt), new Pair<DataType, Object>(DataType.BOOLEAN, isAdmin));
        try {
            this.insertInto("user", args, false);
        }
        catch (SQLException e) {
            return false;
        }
        return true;

    }

    public UserFile[] getAllUserOwnedFiles(String username) throws SQLException {
        String sql = "SELECT DISTINCT FilePath from ownedfiles where username=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        ArrayList<UserFile> files = new ArrayList<>();
        while (rs.next()) {
            String filePath = rs.getString("FilePath");
            UserFile file = new UserFile(true, true, true, filePath, username);
            files.add(file);
        }
        return files.toArray(new UserFile[0]);
    }

    // share a file with another user by adding it to the shared files table
    public boolean shareFile(UserFile file, String whoTo) throws SQLException {
        List<Pair<DataType, Object>> args = List.of(new Pair<>(DataType.TEXT, whoTo), new Pair<>(DataType.TEXT, file.owner), new Pair<>(DataType.TEXT, file.name), new Pair<>(DataType.BOOLEAN, file.canRead), new Pair<>(DataType.BOOLEAN, file.canWrite));
        return this.insertInto(sharedFilesTable, args, true);

    }

    public ArrayList<HashMap<String, Object>> getFileChunks(String username, String filePath) throws SQLException {
        String SQL = "select * from ownedfiles where username=? AND filePath=?";
        PreparedStatement stmt = this.db.prepareStatement(SQL);
        stmt.setString(1, username);
        stmt.setString(2, filePath);
        ResultSet rs = stmt.executeQuery();
        if (rs.next() == false)
            return null;
        else {
            ArrayList<String> pathsToFirstChunk = new ArrayList<>();
            ArrayList<HashMap<String, Object>> files = new ArrayList<>();
            HashMap<String, Object> hashMap = new HashMap<>();
            do {

                pathsToFirstChunk.add(rs.getString("PathToFirstChunk"));
                String secretKeyStr = rs.getString("SecretKey");
                byte[] decodedKey = Base64.getDecoder().decode(secretKeyStr);
                SecretKey originalKey = new SecretKeySpec(decodedKey, 0, decodedKey.length, "AES");

                hashMap.put("secretKey", originalKey);
                files.add(hashMap);
            }

            while (rs.next());
            hashMap.put("pathsToFirstChunk", pathsToFirstChunk);

            return files;
        }
    }

    public boolean addFile(String username, String pathToFirstChunk, String filePath, SecretKey secretKey) throws SQLException {
        try {

            String strSecretKey = Base64.getEncoder().encodeToString(secretKey.getEncoded());

            List<Pair<DataType, Object>> l = List.of(new Pair<>(DataType.TEXT, username), new Pair<>(DataType.TEXT, pathToFirstChunk), new Pair<>(DataType.TEXT, filePath), new Pair<>(DataType.TEXT, strSecretKey));
            return this.insertInto("OwnedFiles", l, true);
        }

        catch (java.sql.SQLIntegrityConstraintViolationException e) {

            return false;
        }
    }

    public boolean grantAccess(String usernameTo, String ownername, String filePath) throws SQLException {
        return false;
    }

    public void clearTable(String tableName) throws SQLException {
        String sql = "DELETE from " + tableName;
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.executeUpdate();

    }

    void init() throws SQLException {
        this.resetDB();
        String sql1 = "create table if not exists " + userTable + " (Username VARCHAR(40) PRIMARY KEY, PasswordHash Text, Salt VARCHAR(16),isAdmin BOOLEAN)";
        this.executeSQL(sql1);
        String sql2 = "create table if not exists " + userOwnedFilesTable + " (Username VARCHAR(40), PathToFirstChunk VARCHAR(400), FilePath VARCHAR(200), SecretKey TEXT, FOREIGN KEY (Username) REFERENCES " + userTable + "(Username), PRIMARY KEY (Username, PathToFirstChunk))";
        this.executeSQL(sql2);
        String sql3 = "CREATE TABLE IF NOT EXISTS " + sharedFilesTable + " (Username VARCHAR(40), Ownername VARCHAR(40), FilePath VARCHAR(200), canRead BOOLEAN, canWrite BOOLEAN, FOREIGN KEY (Username) REFERENCES " + userTable + "(Username), UNIQUE (Username, Ownername, FilePath))";
        this.executeSQL(sql3);
        this.createProcs();
        this.clearTable(userOwnedFilesTable);
        this.addUser("tmp", "tmp", true);
        this.addUser("tmp2", "tmp2", false);
    }

    void deleteTable() throws SQLException {
        String sql = "drop table if exists User";
        PreparedStatement stmt = db.prepareStatement(sql);
        stmt.executeUpdate();
    }

    public Database(String url, String username, String password, boolean init) throws SQLException {
        this.db = DriverManager.getConnection(url, username, password);
        if (init) this.init();

    }

    public boolean fileExists(String owner, String filePath) throws SQLException {
        String sql = "SELECT * from ownedfiles where username=? AND filePath=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, owner);
        stmt.setString(2, filePath);
        ResultSet rs = stmt.executeQuery();
        return rs.next();
    }

    public boolean userHasBeenSharedFile(String username, String owner, String filePath) throws SQLException {
        String sql = "SELECT * from SharedFiles where username=? AND Ownername=? AND FilePath=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        stmt.setString(2, owner);
        stmt.setString(3, filePath);
        ResultSet rs = stmt.executeQuery();
        return rs.next();
    }

    public boolean getUserIsAdmin(String username) throws SQLException {
        String sql = "SELECT * from User where username=? AND isAdmin=1";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        ResultSet res = stmt.executeQuery();
        return res.next();
    }

    // check if a user exists, will return false if the username or password is
    // wrong
    public boolean getUser(String username, String password) throws SQLException {
        String sql = "SELECT * from User where username=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        ResultSet res = stmt.executeQuery();
        if (res.next() == false) return false;

        String salt = res.getString("Salt");
        String storedPasswordHash = res.getString("PasswordHash");

        String passAndSalt = password + salt;
        String passwordHash = this.hashString(passAndSalt);

        if (!passwordHash.equals(storedPasswordHash)) return false;

        return true;
    }

    // returns all files shared with a user
    public UserFile[] getAllUserSharedFiles(String username) throws SQLException {
        String sql = "SELECT * from SharedFiles where username=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);

        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        ArrayList<UserFile> files = new ArrayList<>();
        while (rs.next()) {
            String filePath = rs.getString("FilePath");
            String owner = rs.getString("Ownername");
            boolean canRead = rs.getBoolean("canRead");
            boolean canWrite = rs.getBoolean("canWrite");

            UserFile file = new UserFile(false, canWrite, canRead, filePath, owner);
            files.add(file);
        }

        return files.toArray(new UserFile[0]);

    }

    public boolean canRead(String username, String owner, String path) throws SQLException {
        // check file exists
        boolean exists = (owner.equals(username)) ? this.fileExists(owner, path) : this.userHasBeenSharedFile(username, owner, path);

        if (!exists)
            return false;

        // if exists check if user can download file
        else {
            if (owner.equals(username))
                return true;
            else {
                String sql = "SELECT * from SharedFiles where username=? AND Ownername=? AND FilePath=?";
                PreparedStatement stmt = this.db.prepareStatement(sql);
                stmt.setString(1, username);
                stmt.setString(2, owner);
                stmt.setString(3, path);
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    boolean canRead = rs.getBoolean("canRead");
                    return canRead;
                }
                else
                    return false;
            }
        }

    }

    public void deleteAllFilesAssociatedWithUser(String username) throws SQLException {
        this.deleteUserOwnedFiles(username);
        this.deleteUserSharedFiles(username);
    }

    public void deleteUserSharedFiles(String username) throws SQLException {
        String sql = "DELETE from SharedFiles where username=? or Ownername=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        stmt.setString(2, username);
        stmt.executeUpdate();

    }

    public boolean deleteUserOwnedFile(String username, String filename) {
        try {
            String sql = "DELETE from OwnedFiles where username=? AND FilePath=?";
            PreparedStatement stmt = this.db.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, filename);
            boolean success1 = stmt.executeUpdate() > 0;

            String sharedFileSQL = "DELETE from SharedFiles where Ownername=? AND FilePath=?";
            PreparedStatement sharedFileStmt = this.db.prepareStatement(sharedFileSQL);
            sharedFileStmt.setString(1, username);
            sharedFileStmt.setString(2, filename);
            sharedFileStmt.executeUpdate();

            return success1;
        }
        catch (SQLException e) {
            GlobalLogger.logger.warning(e.getMessage());
            return false;
        }
    }

    public boolean deleteUserOwnedFiles(String username) {
        try {
            String sql = "DELETE from OwnedFiles where username=?";
            PreparedStatement stmt = this.db.prepareStatement(sql);
            stmt.setString(1, username);
            boolean success1 = stmt.executeUpdate() > 0;

            String sharedFileSQL = "DELETE from SharedFiles where Ownername=?";
            PreparedStatement sharedFileStmt = this.db.prepareStatement(sharedFileSQL);
            sharedFileStmt.setString(1, username);
            boolean success2 = sharedFileStmt.executeUpdate() > 0;

            return success1 && success2;
        }
        catch (SQLException e) {
            GlobalLogger.logger.warning(e.getMessage());
            return false;
        }

    }

    public void deleteUser(String username) throws SQLException {

        this.deleteAllFilesAssociatedWithUser(username);

        String sql = "DELETE from User where username=?";
        PreparedStatement stmt = this.db.prepareStatement(sql);
        stmt.setString(1, username);
        stmt.executeUpdate();

    }

    public String[] getFileServerName(String username, String filename) {
        String sql = "SELECT pathToFirstChunk from ownedfiles where username=? AND filePath=?";
        ArrayList<String> files = new ArrayList<>();

        ArrayList<String> fileServers = new ArrayList<>();
        try {
            PreparedStatement stmt = this.db.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, filename);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String pathToFirstChunk = rs.getString("pathToFirstChunk");
                files.add(pathToFirstChunk);
            }

            for (String fileString : files) {
                String[] splitFile = fileString.split("/");
                fileServers.add(splitFile[0]);
            }

        }
        catch (SQLException e) {
            return null;
        }

        return fileServers.toArray(new String[0]);
    }

    public boolean canWrite(String owner, String filename, String username) {
        // check if user owns the file first
        String sql = "SELECT * from ownedfiles where username=? AND filePath=?";
        try {
            PreparedStatement stmt = this.db.prepareStatement(sql);
            stmt.setString(1, owner);
            stmt.setString(2, filename);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return true;
            }
            else {
                String sql2 = "SELECT * from SharedFiles where username=? AND Ownername=? AND FilePath=?";
                PreparedStatement stmt2 = this.db.prepareStatement(sql2);
                stmt2.setString(1, username);
                stmt2.setString(2, owner);
                stmt2.setString(3, filename);
                ResultSet rs2 = stmt2.executeQuery();
                if (rs2.next()) {
                    boolean canWrite = rs2.getBoolean("canWrite");
                    return canWrite;
                }
                else {
                    return false;
                }
            }
        }
        catch (SQLException e) {
            return false;
        }
    }

    public HashSet<UserFile> getAllSharedFiles() {
        String sql = "SELECT * from SharedFiles";
        try {
            PreparedStatement stmt = this.db.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();
            HashSet<UserFile> files = new HashSet<>();
            while (rs.next()) {
                String filePath = rs.getString("FilePath");
                String owner = rs.getString("Ownername");

                boolean canRead = rs.getBoolean("canRead");
                boolean canWrite = rs.getBoolean("canWrite");

                UserFile file = new UserFile(false, canWrite, canRead, filePath, owner);
                files.add(file);
            }

            return files;
        }
        catch (SQLException e) {
            return null;
        }

    }

    public void sync(HashSet<FileHeader> allFiles) {
        try {

            this.clearTable(userOwnedFilesTable);
            for (FileHeader file : allFiles) {

                this.addFile(file.ownername, file.pathtoFirstChunk, file.fileName, file.key);

            }
        }
        catch (SQLException e) {
            GlobalLogger.logger.warning(e.getMessage());
        }
    }

}