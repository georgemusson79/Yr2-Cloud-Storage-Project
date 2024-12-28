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
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.KeyGenerator;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class Chunk implements Serializable {

    public int index;
    public int totalChunks;
    public String fileName;
    private byte[] iv = null;
    private boolean encrypted = false;
    public byte[] data;

    public boolean isEncrypted() {
        return encrypted;
    }

    public static SecretKey genSecretKey() {
        SecretKey key = null;
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
            keyGenerator.init(128);
            key = keyGenerator.generateKey();
        }
        catch (NoSuchAlgorithmException e) {
        }

        return key;
    }

    // encrypts the data array in place, if already encrypted does nothing header
    // info remains unencrypted
    public void encryptData(SecretKey key) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, InvalidAlgorithmParameterException, IllegalBlockSizeException, BadPaddingException {
        if (this.encrypted) return;
        SecureRandom secureRandom = new SecureRandom();
        byte[] initialisationVector = new byte[16];
        secureRandom.nextBytes(initialisationVector);
        IvParameterSpec ivSpec = new IvParameterSpec(initialisationVector);
        SecretKeySpec keySpec = new SecretKeySpec(key.getEncoded(), "AES");

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, ivSpec);

        this.data = cipher.doFinal(this.data);
        this.iv = initialisationVector;

        this.encrypted = true;

    }

    // decrypts the data array in place, if raw data already present does nothing
    public void decryptData(SecretKey key) throws NoSuchAlgorithmException, NoSuchPaddingException, InvalidKeyException, InvalidAlgorithmParameterException, IllegalBlockSizeException, BadPaddingException {
        if (!this.encrypted) return;
        IvParameterSpec ivSpec = new IvParameterSpec(this.iv);
        SecretKeySpec keySpec = new SecretKeySpec(key.getEncoded(), "AES");

        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
        this.data = cipher.doFinal(this.data);

    }

    public Chunk(String filename, int index, int totalChunks, byte[] data) {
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
