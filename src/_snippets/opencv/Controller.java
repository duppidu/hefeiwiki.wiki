package _snippets.opencv;

import java.io.ByteArrayInputStream;
import java.util.Timer;
import java.util.TimerTask;

import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.highgui.Highgui;
import org.opencv.highgui.VideoCapture;
import org.opencv.imgproc.Imgproc;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

public class Controller
{
  @FXML
  private Button startBtn;
  @FXML
  private ImageView currentFrame;

  private Pane root;
  private Timer timer;
  private VideoCapture capture = new VideoCapture();

  @FXML
  protected void startCamera(ActionEvent event)
  {
    if (root != null)                                                           // check: the main class is accessible?
    {
      final ImageView frameView = currentFrame;                                 // get the ImageView object for showing the video stream
      if (!capture.isOpened())
      {
        capture.open(0);                                                        // start the video capture
        TimerTask frameGrabber = new TimerTask()                                // grab a frame every 100 ms (10 frames/sec)
        {
          @Override
          public void run()
          {
            Image tmp = grabFrame();
            Platform.runLater(() ->
            {
              frameView.setImage(tmp);
            });
          }
        };
        timer = new Timer();
        timer.schedule(frameGrabber, 0, 100);                                   //set the timer scheduling, this allow you to perform frameGrabber every 100ms;         
        startBtn.setText("Stop Camera");
      } else
      {
        startBtn.setText("Start Camera");
        if (timer != null)                                                      // stop the timer
        {
          timer.cancel();
          timer = null;
        }
        capture.release();                                                      // release the camera
        frameView.setImage(null);                                               // clear the image container
      }
    }
  }
  
  private Image grabFrame()
  {
    Image imageToShow = null;
    Mat frame = new Mat();
    if (capture.isOpened())                                                     // check if the capture is open
    {
      try
      {
        capture.read(frame);                                                    // read the current frame    
        if (!frame.empty())                                                     // if the frame is not empty, process it
        {
          Imgproc.cvtColor(frame, frame, Imgproc.COLOR_BGR2GRAY);           // convert the image to gray scale 
          imageToShow = mat2Image(frame);                                       // convert the Mat object (OpenCV) to Image (JavaFX)
        }
      } catch (Exception e)
      {
        System.err.println("ERROR: " + e.getMessage());                         // log the error
      }
    }
    return imageToShow;
  }

  private Image mat2Image(Mat frame)
  {
    MatOfByte buffer = new MatOfByte();                                         // create a temporary buffer
    Highgui.imencode(".png", frame, buffer);                                    // encode the frame in the buffer
    return new Image(new ByteArrayInputStream(buffer.toArray()));               // build and return an Image created from the image encoded in the buffer
  }

  public void setRootElement(Pane root)
  {
    this.root = root;
  }
}
