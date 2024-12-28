package sys_software_project;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidObjectException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.RandomAccessFile;
import java.io.Serializable;
import java.nio.file.Files;

public class Chunk implements Serializable {

    public int index;
    public int totalChunks;
    public String fileName;
    public byte[] data;

    Chunk(String filename, int index, int totalChunks, byte[] data) {
        this.index = index;
        this.data = data;
        this.fileName = filename;
        this.totalChunks = totalChunks;
    }

    @SuppressWarnings("ConvertToTryWithResources")
    public static Chunk getFileAsChunk(String filename) throws FileNotFoundException, IOException, ClassNotFoundException {
        ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filename));
        Object obj = ois.readObject();
        ois.close();

        if (obj instanceof Chunk)

            return (Chunk) obj;

        else
            throw new InvalidObjectException("File is not of type chunk");

    }

    public static void assembleFile(String dirToFirstChunk, String chunkName, String outputDir) throws IOException, ClassNotFoundException {

        Chunk first = Chunk.getFileAsChunk(dirToFirstChunk + chunkName);
        String filename = outputDir + first.fileName;
        File f = new File(filename);
        FileOutputStream fos = new FileOutputStream(f);

        try {
            for (int i = 0; i < first.totalChunks; i++) {
                Chunk c = Chunk.getFileAsChunk(dirToFirstChunk + first.fileName + i + ".chunk");
                fos.write(c.data);
            }
            fos.close();
        }
        catch (Exception e) {
            fos.close();
            f.delete();
            throw e;
        }

    }

    public boolean writeChunk(String directory) throws FileNotFoundException, IOException {
        if (this.totalChunks == 0) return false;
        String chunkPath = directory + this.fileName + index + ".chunk";
        File f = new File(chunkPath);

        File parentDir = f.getParentFile();
        if (!parentDir.exists()) {
            parentDir.mkdirs();
            f.createNewFile();
        }
        ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(f));
        oos.writeObject(this);
        oos.close();
        return true;
    }
}
