package sys_software_project.UI;

import javafx.scene.layout.VBox;
import sys_software_project.client.UserFile;

public class FileVBox extends VBox {
    private UserFile file;

    public FileVBox(UserFile file, double spacing) {
        super(spacing);
        this.file = file;
    }

    public UserFile getFile() {
        return file;
    }
}
