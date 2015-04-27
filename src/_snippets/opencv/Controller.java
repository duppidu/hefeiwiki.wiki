package _snippets.opencv;

import java.net.URL;
import java.util.ResourceBundle;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

public class Controller implements ImageListener, Initializable
{
  @FXML
  private ImageView currentFrame;

  private ImgAlgo imgAlgo;

  @FXML
  protected void startCamera(ActionEvent event)
  {
    imgAlgo = new ImgAlgo();
    imgAlgo.addListener(this);
    ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    ScheduledFuture<?> scheduleAtFixedRate = scheduler.scheduleAtFixedRate(imgAlgo, 0, 100, TimeUnit.MILLISECONDS);
  }

  @FXML
  protected void stopCamera(ActionEvent event)
  {
    imgAlgo.removeListener();
  }

  @Override
  public void update(Image img)
  {
    currentFrame.setImage(img);
  }

  @Override
  public void initialize(URL location, ResourceBundle resources)
  {
  }
}
