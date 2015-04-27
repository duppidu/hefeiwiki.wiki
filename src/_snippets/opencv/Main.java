package _snippets.opencv;

import org.opencv.core.Core;

import javafx.application.Application;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.fxml.FXMLLoader;

public class Main extends Application
{
  private Controller controller;
  @Override
  public void start(Stage primaryStage)
  {
    try
    {
      FXMLLoader loader = new FXMLLoader(getClass().getResource("View.fxml"));
      BorderPane root = (BorderPane) loader.load();
      Scene scene = new Scene(root);
      primaryStage.setScene(scene);
      primaryStage.show();

      //controller = loader.getController();
      //controller.setRootElement(root);
    } catch (Exception e)
    {
      e.printStackTrace();
    }
  }

  @Override
  public void stop()
  {
    controller=null;
  }
  
  public static void main(String[] args)
  {
    System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
    launch(args);
  }
}
