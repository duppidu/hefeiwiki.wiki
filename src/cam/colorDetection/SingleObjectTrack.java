package cam.colorDetection;

import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Observable;
import java.util.Observer;

import javax.swing.JFrame;
import javax.swing.JPanel;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.highgui.*;
import org.opencv.imgproc.*;
import org.opencv.core.CvType;

class Panel extends JPanel
{
    private static final long serialVersionUID = 1L;
    private BufferedImage image;

    // Create a constructor method  
    public Panel()
    {
        super();
    }

    private BufferedImage getimage()
    {
        return image;
    }

    public void setimage(BufferedImage newimage)
    {
        image = newimage;
        return;
    }

    public void setimagewithMat(Mat newimage)
    {
        image = this.matToBufferedImage(newimage);
        return;
    }

    /**
     * Converts/writes a Mat into a BufferedImage.
     *
     * @param matrix Mat of type CV_8UC3 or CV_8UC1
     * @return BufferedImage of type TYPE_3BYTE_BGR or TYPE_BYTE_GRAY
     */
    public BufferedImage matToBufferedImage(Mat matrix)
    {
        int cols = matrix.cols();
        int rows = matrix.rows();
        int elemSize = (int) matrix.elemSize();
        byte[] data = new byte[cols * rows * elemSize];
        int type;
        matrix.get(0, 0, data);
        switch (matrix.channels())
        {
            case 1:
                type = BufferedImage.TYPE_BYTE_GRAY;
                break;
            case 3:
                type = BufferedImage.TYPE_3BYTE_BGR;
                // bgr to rgb  
                byte b;
                for (int i = 0; i < data.length; i = i + 3)
                {
                    b = data[i];
                    data[i] = data[i + 2];
                    data[i + 2] = b;
                }
                break;
            default:
                return null;
        }
        BufferedImage image2 = new BufferedImage(cols, rows, type);
        image2.getRaster().setDataElements(0, 0, cols, rows, data);
        return image2;
    }

    @Override
    protected void paintComponent(Graphics g)
    {
        super.paintComponent(g);
        //BufferedImage temp=new BufferedImage(640, 480, BufferedImage.TYPE_3BYTE_BGR);  
        BufferedImage temp = getimage();
        //Graphics2D g2 = (Graphics2D)g;
        if (temp != null)
        {
            g.drawImage(temp, 10, 10, temp.getWidth(), temp.getHeight(), this);
        }
    }
}

public class SingleObjectTrack implements Observer
{
    VideoCapture capture;
    Mat array255;
    List<Mat> lhsv = new ArrayList<>(3);
    Mat distance;
    double[] data = new double[3];

    JFrame frame1, frame2;
    Sliders sliders;
    Panel panel1, panel2;
    Mat webcam_image, hsv_image, thresholded, thresholded2;
    Scalar hsv_min, hsv_max, hsv_min2, hsv_max2;
    int lampXMin, lampXMax, lampYMin, lampYMax;
    boolean colorDetected;

    public static void main(String arg[])
    {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        SingleObjectTrack so = new SingleObjectTrack();
        so.trackGreen();
        return;
    }

    public SingleObjectTrack()
    {
        frame1 = new JFrame("Camera");
        frame1.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame1.setSize(1366, 768);
        frame1.setBounds(0, 0, frame1.getWidth(), frame1.getHeight());
        panel1 = new Panel();
        frame1.setContentPane(panel1);
        frame1.setVisible(true);
        frame2 = new JFrame("HSV");
        frame2.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame2.setSize(1366, 768);
        frame2.setBounds(300, 100, frame2.getWidth() + 300, 100 + frame2.getHeight());
        panel2 = new Panel();
        frame2.setContentPane(panel2);
        frame2.setVisible(true);

        sliders = new Sliders();
        sliders.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        sliders.setSize(600, 200);
        sliders.setVisible(true);

        //-- 2. Read the video stream  
        capture = new VideoCapture(0);
        //capture.set(15, 30);
        webcam_image = new Mat();
        hsv_image = new Mat();
        thresholded = new Mat();
        thresholded2 = new Mat();
        capture.read(webcam_image);
        frame1.setSize(webcam_image.width() + 40, webcam_image.height() + 60);
        frame2.setSize(webcam_image.width() + 40, webcam_image.height() + 60);

        array255 = new Mat(webcam_image.height(), webcam_image.width(), CvType.CV_8UC1);
        array255.setTo(new Scalar(255));
        Mat s = new Mat();
        s.ones(new Size(hsv_image.width(), hsv_image.height()), CvType.CV_8UC1);
        Mat v = new Mat();
        v.ones(new Size(hsv_image.width(), hsv_image.height()), CvType.CV_8UC1);
        Mat h = new Mat();
        h.ones(new Size(hsv_image.width(), hsv_image.height()), CvType.CV_8UC1);
        distance = new Mat(webcam_image.height(), webcam_image.width(), CvType.CV_8UC1);
    //new Mat();//new Size(webcam_image.width(),webcam_image.height()),CvType.CV_8UC1);  

        // The function later will do it... (to a 1*N*CV_32FC3)  
        // Schieber werte in anderem Frame    
        hsv_min = new Scalar(3, 140, 100, 0);
        hsv_max = new Scalar(20, 255, 255, 0);
        hsv_min2 = new Scalar(25, 100, 100, 0);
        hsv_max2 = new Scalar(33, 255, 255, 0);
    }

    private void trackGreen()
    {
        if (capture.isOpened())
        {
            while (true)
            {
                capture.read(webcam_image);
                if (!webcam_image.empty())
                {
                    sliders.getValues(hsv_min, hsv_max, hsv_min2, hsv_max2);

                    //  (hsv_min,hsv_max,hsv_min2,hsv_max2);
                    // One way to select a range of colors by Hue  
                    Imgproc.cvtColor(webcam_image, hsv_image, Imgproc.COLOR_BGR2HSV);
                    Core.inRange(hsv_image, hsv_min, hsv_max, thresholded);
                    Core.inRange(hsv_image, hsv_min2, hsv_max2, thresholded2);
                    Core.bitwise_or(thresholded, thresholded2, thresholded);
                    Imgproc.erode(thresholded, thresholded, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new Size(8, 8)));
                    Imgproc.dilate(thresholded, thresholded, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new Size(8, 8)));

                    // Notice that the thresholds don't really work as a "distance"  
                    // Ideally we would like to cut the image by hue and then pick just  
                    // the area where S combined V are largest.  
                    // Strictly speaking, this would be something like sqrt((255-S)^2+(255-V)^2)>Range  
                    // But if we want to be "faster" we can do just (255-S)+(255-V)>Range  
                    // Or otherwise 510-S-V>Range  
                    // Anyhow, we do the following... Will see how fast it goes...  
                    Core.split(hsv_image, lhsv); // We get 3 2D one channel Mats  
                    Mat s = lhsv.get(1);
                    Mat v = lhsv.get(2);
                    Core.subtract(array255, s, s);
                    Core.subtract(array255, v, v);
                    s.convertTo(s, CvType.CV_32F);
                    v.convertTo(v, CvType.CV_32F);
                    Core.magnitude(s, v, distance);
                    Core.inRange(distance, new Scalar(0.0), new Scalar(200.0), thresholded2);
                    Core.bitwise_and(thresholded, thresholded2, thresholded);

                    // Apply the Hough Transform to find the circles  
                    Imgproc.GaussianBlur(thresholded, thresholded, new Size(9, 9), 0, 0);
                    List<MatOfPoint> contours = new ArrayList<>();

                    //Findet und zeigt die Konturen der jeweiligen Farbe an
                    Imgproc.findContours(thresholded, contours, thresholded2, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);
                    Imgproc.drawContours(webcam_image, contours, -1, new Scalar(255, 0, 0), 2);

                    // sucht nach linien im Bild
                    lines();

                    panel1.setimagewithMat(webcam_image);
                    panel2.setimagewithMat(hsv_image);
                    distance.convertTo(distance, CvType.CV_8UC1);
                    frame1.repaint();
                    frame2.repaint();

                } else
                {
                    System.out.println(" --(!) No captured frame -- Break!");
                    break;
                }
            }
        }
    }

    public void lines()
    {
        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 70, 10, 8);
        lampXMin = 250;
        lampXMax = 350;
        lampYMin = 190;
        lampYMax = 235;
        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);
           

            
            //eingrenzung der Lampen Position
            if (val[0] > lampXMin && val[0] < lampXMax && val[1] > lampYMin && val[1] < lampYMax)

            {
                Core.line(webcam_image, new Point(val[0], val[1]), new Point(val[2], val[3]), new Scalar(0, 0, 255), 1);
                System.out.println("Color detected");
                //ausgabe des Startpunktes (X,Y) in die konsolo
            System.out.println("X:" + val[0] + "  " + "Y:" + val[1]);
                colorDetected = true;

            } else
            {
                colorDetected = false;
            }

        }

    }

    @Override
    public void update(Observable o, Object arg
    )
    {
    }
}
