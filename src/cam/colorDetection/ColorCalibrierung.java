package cam.colorDetection;

import java.util.ArrayList;
import java.util.List;
import java.util.Observable;
import java.util.Observer;

import javax.swing.JFrame;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.highgui.*;
import org.opencv.imgproc.*;
import org.opencv.core.CvType;

public class ColorCalibrierung implements Observer
{
    VideoCapture capture;
    Mat array255;
    List<Mat> lhsv = new ArrayList<>(3);
    Mat distance;
    double[] data = new double[3];

    JFrame frame1, frame2, frame3, frame4;
    Sliders sliders;
    Panel panel1, panel2, panel3, panel4;
    Mat webcam_image, hsv_image, thresholded, thresholded2;
    Scalar hsv_min, hsv_max, hsv_min2, hsv_max2;
    int lampXMin, lampXMax, lampYMin, lampYMax;
    boolean colorDetected;
    int startXMin, startXMax, startYMin, startYMax;
    int endXMin, endXMax, endYMin, endYMax;

    public static void main(String arg[])
    {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        ColorCalibrierung so = new ColorCalibrierung();
        so.trackGreen();
        return;
    }

    public ColorCalibrierung()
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

                    // =====nimmt die Slider Values=============================
                    //sliders.getValues(hsv_min, hsv_max, hsv_min2, hsv_max2);
                    //===========================================================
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
                    //  Mat circles = new Mat();

                    //  Imgproc.HoughCircles(thresholded, circles, Imgproc.CV_HOUGH_GRADIENT, 2, thresholded.height() / 8, 200, 100, 0, 0);
                    Imgproc.findContours(thresholded, contours, thresholded2, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);
                    Imgproc.drawContours(webcam_image, contours, -1, new Scalar(255, 0, 0), 2);

                    Imgproc.Canny(thresholded, thresholded, 500, 250);
                    //-- 4. Add some info to the image  
                    Core.line(webcam_image, new Point(150, 50), new Point(202, 200), new Scalar(100, 10, 10)/*CV_BGR(100,10,10)*/, 3);
                    Core.circle(webcam_image, new Point(210, 210), 10, new Scalar(100, 10, 10), 3);
                    data = webcam_image.get(210, 210);
                    Core.putText(webcam_image, String.format("(" + String.valueOf(data[0]) + "," + String.valueOf(data[1]) + "," + String.valueOf(data[2]) + ")"), new Point(30, 30), 3, 1.0, new Scalar(100, 10, 10, 255), 3);

                    // surchRed();
                    //surchOrange();
                    surchGreen();
                    drawHelpLines();

                    Core.line(hsv_image, new Point(150, 50), new Point(202, 200), new Scalar(100, 10, 10)/*CV_BGR(100,10,10)*/, 3);
                    Core.circle(hsv_image, new Point(210, 210), 10, new Scalar(100, 10, 10), 3);
                    data = hsv_image.get(210, 210);
                    Core.putText(hsv_image, String.format("(" + String.valueOf(data[0]) + "," + String.valueOf(data[1]) + "," + String.valueOf(data[2]) + ")"), new Point(30, 30), 3 //FONT_HERSHEY_SCRIPT_SIMPLEX  
                            , 1.0, new Scalar(100, 10, 10, 255), 3);

                    distance.convertTo(distance, CvType.CV_8UC1);
                    Core.line(distance, new Point(150, 50), new Point(202, 200), new Scalar(100)/*CV_BGR(100,10,10)*/, 3);
                    Core.circle(distance, new Point(210, 210), 10, new Scalar(100), 3);
                    data = (double[]) distance.get(210, 210);
                    //getCoordinates(thresholded);
                    Core.putText(distance, String.format("(" + String.valueOf(data[0]) + ")"), new Point(30, 30), 3 //FONT_HERSHEY_SCRIPT_SIMPLEX  
                            , 1.0, new Scalar(100), 3);
                           //-- 5. Display the image  

                    //System.out.println(data[1]);
                    panel1.setimagewithMat(webcam_image);
                    panel2.setimagewithMat(hsv_image);
                    //panel2.setimagewithMat(s);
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

    public void surchRed()
    {
        hsv_min = new Scalar(0, 80, 62, 0);
        hsv_max = new Scalar(2, 255, 255, 0);
        hsv_min2 = new Scalar(175, 180, 14, 0);
        hsv_max2 = new Scalar(179, 255, 235, 0);

        startXMin = 280;
        startXMax = 390;
        startYMin = 80;
        startYMax = 160;
        endXMin = 280;
        endXMax = 390;
        endYMin = 80;
        endYMax = 160;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 8);

        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {

                //Linien gefundene Linien werden gezeichnet
                Core.line(webcam_image, new Point(val[0], val[1]), new Point(val[2], val[3]), new Scalar(0, 0, 0), 1);

                //System.out.println("Color detected");
                //ausgabe des Startpunktes (X,Y) in die konsolo
                System.out.println("Anfang X:" + val[0] + "  " + "Y:" + val[1] + "    Ende X:" + val[2] + "  " + "Y:" + val[3]);

            }

        }

    }

    /**
     * Verändert die hsv Variablen so das sie auf die Orangefabe zutreffen
     * grenzt mit X und Y den suchbereich auf dem Bild ein
     */
    public void surchOrange()
    {
        hsv_min = new Scalar(3, 140, 100, 0);
        hsv_max = new Scalar(20, 255, 255, 0);
        hsv_min2 = new Scalar(22, 100, 100, 0);
        hsv_max2 = new Scalar(33, 255, 255, 0);

        startXMin = 280;
        startXMax = 390;
        startYMin = 200;
        startYMax = 300;
        endXMin = 280;
        endXMax = 390;
        endYMin = 200;
        endYMax = 300;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 8);

        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {

                //Linien gefundene Linien werden gezeichnet
                Core.line(webcam_image, new Point(val[0], val[1]), new Point(val[2], val[3]), new Scalar(0, 0, 0), 1);

                //System.out.println("Color detected");
                //ausgabe des Startpunktes (X,Y) in die konsolo
                System.out.println("Anfang X:" + val[0] + "  " + "Y:" + val[1] + "    Ende X:" + val[2] + "  " + "Y:" + val[3]);

            }

        }
    }

    /**
     * Verändert die hsv Variablen so das sie auf die Grünefabe zutreffen grenzt
     * mit X und Y den suchbereich auf dem Bild ein
     */
    public void surchGreen()
    {

        /*
         hsv_min = new Scalar(52, 62, 43, 0);
         hsv_max = new Scalar(95, 146, 174, 0);
         hsv_min2 = new Scalar(38, 11, 0, 0);
         hsv_max2 = new Scalar(79, 255, 103, 0);
         */
        hsv_min = new Scalar(0, 0, 160, 0);
        hsv_max = new Scalar(255, 55, 255, 0);
        hsv_min2 = new Scalar(0, 0, 160, 0);
        hsv_max2 = new Scalar(255, 55, 255, 0);

        startXMin = 280;
        startXMax = 390;
        startYMin = 340;
        startYMax = 440;
        endXMin = 280;
        endXMax = 390;
        endYMin = 340;
        endYMax = 440;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 5, 1, 8);

        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {

                //Linien gefundene Linien werden gezeichnet
                Core.line(webcam_image, new Point(val[0], val[1]), new Point(val[2], val[3]), new Scalar(0, 0, 0), 1);

                //System.out.println("Color detected");
                //ausgabe des Startpunktes (X,Y) in die konsolo
                System.out.println("Anfang X:" + val[0] + "  " + "Y:" + val[1] + "    Ende X:" + val[2] + "  " + "Y:" + val[3]);

            }

        }
    }

    public void drawHelpLines()
    {
        //Lines in X
        Core.line(webcam_image, new Point(0, 80), new Point(640, 80), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(0, 160), new Point(640, 160), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(0, 240), new Point(640, 240), new Scalar(0, 180, 0), 2);
        Core.line(webcam_image, new Point(0, 320), new Point(640, 320), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(0, 400), new Point(640, 400), new Scalar(0, 180, 0), 1);

        //Lines in Y
        Core.line(webcam_image, new Point(80, 0), new Point(80, 480), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(160, 0), new Point(160, 480), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(240, 0), new Point(240, 480), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(320, 0), new Point(320, 480), new Scalar(0, 180, 0), 2);
        Core.line(webcam_image, new Point(400, 0), new Point(400, 480), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(480, 0), new Point(480, 480), new Scalar(0, 180, 0), 1);
        Core.line(webcam_image, new Point(560, 0), new Point(560, 480), new Scalar(0, 180, 0), 1);

    }

    @Override
    public void update(Observable o, Object arg
    )
    {
    }
}
