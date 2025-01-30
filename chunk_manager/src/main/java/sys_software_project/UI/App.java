package sys_software_project.UI;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import sys_software_project.LoadBalancer.Client;
import sys_software_project.client.UserFile;

public class App extends Application {
    @Override
    public void start(Stage primaryStage) throws IOException, InterruptedException, ExecutionException {

        // Thread.sleep(5000);
        // Client c = new Client("localhost", 50);

        MainController mc = new MainController(null);
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/Login.fxml"));
        loader.setController(mc);
        Parent root = loader.load();
        Scene scene = new Scene(root);
        primaryStage.setScene(scene);
        primaryStage.show();

        // c.login("tmp", "tmp");
        // CompletableFuture<Object> await = new CompletableFuture<>();
        // c.uploadFile(await);
        // await.get();

        // UserFile[] content = c.getUserFiles();
        // c.shareFile("tmp2", c.getUserFiles()[0].name, true, true);
        // // System.out.println("next");

        // c.login("tmp2", "tmp2");
        // UserFile[] content2 = c.getUserFiles();
        // c.downloadFile("C:\\Users\\george\\Downloads\\Screenshot (239).png",
        // c.getUserFiles()[0].name, "tmp");

        // c.deleteUser("tmp2");

        // while (true) {

        // }
    }

    public App() {

    }

    public static void main(String[] args) {
        launch();
    }
}