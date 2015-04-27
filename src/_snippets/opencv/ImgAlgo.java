package _snippets.opencv;

import java.io.ByteArrayInputStream;
import javafx.scene.image.Image;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.highgui.Highgui;
import org.opencv.highgui.VideoCapture;
import org.opencv.imgproc.Imgproc;

/**
 *
 * @author alain_000
 */
public class ImgAlgo implements Runnable
{
  private ImageListener listener;
  private VideoCapture capture;
  private Mat frame;

  public void addListener(ImageListener iL)
  {
    listener = iL;
  }

  public void removeListener()
  {
    listener=null;  
  }
  
  public ImgAlgo()
  {
    capture = new VideoCapture();
    startCam();
  }

  public void startCam()
  {
    if (!capture.isOpened())
    {
      capture.open(0);                                                        // start the video capture
    }
  }

  public void stopCam()
  {
    capture.release();
  }

  private void calcFrame()
  {
    frame = new Mat();
    if (capture.isOpened())                                                     // check if the capture is open
    {
      try
      {
        capture.read(frame);                                                    // read the current frame    
        if (!frame.empty())                                                     // if the frame is not empty, process it
        {
          Imgproc.cvtColor(frame, frame, Imgproc.COLOR_BGR2GRAY);           // convert the image to gray scale 
        }
      } catch (Exception e)
      {
        System.err.println("ERROR: " + e.getMessage());                         // log the error
      }
    }
  }

  private Image mat2Image(Mat frame)
  {
    MatOfByte buffer = new MatOfByte();                                         // create a temporary buffer
    Highgui.imencode(".png", frame, buffer);                                    // encode the frame in the buffer
    return new Image(new ByteArrayInputStream(buffer.toArray()));               // build and return an Image created from the image encoded in the buffer
  }

  @Override
  public void run()
  {
    calcFrame();
    listener.update(mat2Image(frame));
  }
}
