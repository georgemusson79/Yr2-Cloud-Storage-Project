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

    public ChunkStream(int chunkSzBytes, String path) throws IOException {
        this.file = new File(path);
        this.fStream = new FileInputStream(this.file);
        this.chunkSzBytes = chunkSzBytes;
        this.totalChunks = (int) Math.ceil((double) this.fStream.available() / chunkSzBytes);
    }

    public String getFilename() {
        return this.file.getName();
    }

    public boolean isEndOfFile() throws IOException {
        if (this.fStream.available() == 0)
            return true;
        return false;
    }

    public Chunk getNextChunk() throws IOException {
        int sz = (this.fStream.available() > this.chunkSzBytes) ? this.chunkSzBytes : this.fStream.available();
        if (sz == 0)
            return null;
        byte[] data = new byte[sz];
        this.fStream.read(data);
        Chunk c = new Chunk(this.file.getName(), index, totalChunks, data);
        index++;
        return c;
    }

    public void close() {
        try {
            this.fStream.close();
        } catch (IOException e) {
        }

    }
}
