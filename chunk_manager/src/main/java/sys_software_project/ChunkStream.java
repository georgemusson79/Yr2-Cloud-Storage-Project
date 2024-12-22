package sys_software_project;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

public class ChunkStream {
    private int index = 0;
    private int chunkSzBytes = 0;
    private FileInputStream fStream;
    private File file;
    private int totalChunks;
    private String path;

    public ChunkStream(int chunkSzBytes, String path) throws IOException {
        this.file = new File(path);
        this.fStream = new FileInputStream(this.file);
        this.chunkSzBytes = chunkSzBytes;
        this.path = path;
        this.totalChunks = Math.ceilDiv(this.fStream.available(), chunkSzBytes);
    }

    public String getFilename() {
        return this.file.getName();
    }

    public boolean isEndOfFile() throws IOException {
        if (this.fStream.available() == 0) return true;
        return false;
    }

    public Chunk getNextChunk() throws IOException {
        int sz = (this.fStream.available() > this.chunkSzBytes) ? this.chunkSzBytes : this.fStream.available();
        byte[] data = new byte[sz];
        this.fStream.read(data);
        Chunk c = new Chunk(this.file.getName(), index, totalChunks, data);
        index++;
        return c;
    }

}
