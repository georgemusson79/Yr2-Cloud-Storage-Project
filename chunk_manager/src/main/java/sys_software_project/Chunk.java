package sys_software_project;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;

public class Chunk {

    public int index;
    public String fileName;
    public byte[] data;

    Chunk(String filename, int index, byte[] data) {
        this.index = index;
        this.data = data;
        this.fileName = filename;
    }

    @SuppressWarnings("ConvertToTryWithResources")
    static Chunk getFileAsChunk(String filename) {
        Chunk c = new Chunk(filename, 0, null);
        File f = new File(filename);
        try {
            RandomAccessFile fw = new RandomAccessFile(f, "r");
            c.data = new byte[(int) f.length()];
            fw.read(c.data);
            fw.close();
        } catch (IOException e) {
            System.out.println(e);
        }
        return c;
    }

    public void writeChunk() {
        File f = new File(this.fileName + index + ".chunk");
        try {
            Files.write(f.toPath(), data);
        } catch (IOException e) {
            System.out.println(e);
        }
    }
}
