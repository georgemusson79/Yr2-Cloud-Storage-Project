package sys_software_project;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;

public class FileMgr {

    public File currentFile = null;
    private RandomAccessFile fReader = null;

    public ArrayList<Chunk> splitChunks(int chunkSize) throws IOException {
        ArrayList<Chunk> chunks = new ArrayList<Chunk>();
        if (this.currentFile != null) {

            long fSz = currentFile.length();
            int pos = 0;
            int i = 0;
            while (pos < fSz) {
                int sz = (fSz - pos < chunkSize) ? (int) (fSz - pos) : chunkSize;
                byte[] buffer = new byte[sz];
                fReader.seek(pos);
                fReader.read(buffer, 0, sz);
                chunks.add(new Chunk(currentFile.getName(), i, buffer));
                pos += sz;
                i++;

            }
        }
        return chunks;

    }

    public void writeChunks(ArrayList<Chunk> chunks) {
        for (Chunk c : chunks) {
            c.writeChunk();
        }

    }

    static void readChunksIntoFile(String filename) {
        File f = new File(filename);
        File folder = new File(System.getProperty("user.dir"));
        int chunkCount = 0;
        try {
            try (RandomAccessFile f2 = new RandomAccessFile(f, "rw")) {
                for (File childFile : folder.listFiles()) {
                    String extension = "";

                    int i = childFile.getAbsolutePath().lastIndexOf('.');
                    if (i > 0) {
                        extension = childFile.getAbsolutePath().substring(i + 1);
                    }

                    if (extension.equals("chunk")) {
                        Chunk c = Chunk.getFileAsChunk(filename + chunkCount + ".chunk");
                        System.out.println(c.fileName);
                        f2.write(c.data);
                        chunkCount++;
                    }

                }
            }
        } catch (Exception e) {
            System.out.println(e);
        }
    }

    public void loadFile(String path) {

        this.currentFile = new File(path);
        try {
            this.fReader = new RandomAccessFile(this.currentFile, "r");
        } catch (FileNotFoundException e) {
            System.out.println(e);
        }
    }
}
