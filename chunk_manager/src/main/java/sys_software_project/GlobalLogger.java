package sys_software_project;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

public class GlobalLogger {
    private static FileHandler fileHandler;
    public static Logger logger = Logger.getLogger(GlobalLogger.class.getName());

    static {
        // try {

        // // fileHandler = new FileHandler("application.log", true);
        // // fileHandler.setLevel(Level.ALL);
        // // GlobalLogger.logger.addHandler(fileHandler);

        // }
        // catch (IOException e) {
        // e.printStackTrace();
        // }
    }

}
