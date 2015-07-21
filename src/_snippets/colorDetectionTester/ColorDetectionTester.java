package _snippets.colorDetectionTester;

import cam.Lamps;
import comm.MqttCom;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Observable;
import java.util.Observer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.swing.JFrame;
import javax.swing.JPanel;
import org.eclipse.paho.client.mqttv3.MqttException;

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

public class ColorDetectionTester implements Observer, Runnable
{
//Scheduler
    private ScheduledExecutorService scheduler;
    MqttCom mqtt;
    VideoCapture capture;

    Mat array255;
    List<Mat> lhsv = new ArrayList<>(3);
    Mat distance;
    double[] data = new double[3];

    JFrame frame1, frame2;
    Sliders sliders;
    Panel panel1, panel2;

    //Matrixen der verschiedenen Bilder
    Mat webcam_image, hsv_image, thresholded, thresholded2;
    //Farbwerte in HSV
    Scalar hsv_min, hsv_max, hsv_min2, hsv_max2;
    //Objekt der Lampensäule die dan an den Broker geschickt wird
    Lamps l1 = new Lamps();
    //Startwerte der Position der gesuchten Farbe
    int startXMin, startXMax, startYMin, startYMax;
    //Schlusswerte der Position der gesuchten Farbe
    int endXMin, endXMax, endYMin, endYMax;
    //wird True wenn eine Farbe erkannt wird
    boolean redDetected, orangeDetected, greenDetected;
    //Farbe die gesucht wird
    String colorToTrack = "red";
    //zählt die anzahl Suchen 
    int trackCount = 1;
    //Anzahl wie oft jede Farbe gesucht wird
    int ANZCOUNTS = 41;
    //Tolleranz wie oft die Farbe nicht erkannt werden darf so dass sie immernoch als nicht leuchtend zählt
    int COUNTTOLLERANZ = 8;
    //Zähler wie oft eine Farbe nicht gefunden wird
    int countRed, countOrange, countGreen;
    
    //startet die Lampen detektierung
    boolean startDetection = true;

    //DS 
    boolean onDS = false;

    //Richtung der dedektierung
    boolean searchMiddle = true,
            searchLeft = false,
            searchRight = false;

    public ColorDetectionTester()
    {
        
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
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

//Scheduler Pool
        scheduler = Executors.newScheduledThreadPool(1);
        //Attribute des Schedulers
        scheduler.scheduleAtFixedRate(this, 1000, 50, TimeUnit.MILLISECONDS);

        //mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "ColorTracking");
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

        // The function later will do it... (to a 1*N*CV_32FC3)  
        // Schieber werte in anderem Frame    
        hsv_min = new Scalar(1, 1, 1, 0);
        hsv_max = new Scalar(0, 0, 0, 0);
        hsv_min2 = new Scalar(1, 1, 1, 0);
        hsv_max2 = new Scalar(0, 0, 0, 0);
    }

    /**
     * Es wird immer nach nichtleuchtenden Farben gesucht da diese einfacher
     * einzustellen sind
     */
    private void trackColor()
    {
        if (capture.isOpened())
        {

            capture.read(webcam_image);
            if (!webcam_image.empty())
            {

                // =====nimmt die Slider Values=============================
                //sliders.getValues(hsv_min, hsv_max, hsv_min2, hsv_max2);
                //===========================================================
                //Konvertiert das normale Webcamp-Bild von BGR in ein HSV Bild und schreibt dieses in die hsv_image matrix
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

                Imgproc.GaussianBlur(thresholded, thresholded, new Size(9, 9), 0, 0);
                List<MatOfPoint> contours = new ArrayList<>();

                //Findet und zeigt die Konturen der jeweiligen Farbe an
                Imgproc.findContours(thresholded, contours, thresholded2, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);
                Imgproc.drawContours(webcam_image, contours, -1, new Scalar(255, 0, 0), 2);
                drawHelpLines();

                // wählt aus welche Farbe gesucht werden soll und startet danach die jeweilige suche
                switch (colorToTrack)
                {
                    case "red":
                        searchRed();
                        break;
                    case "orange":
                        searchOrange();
                        break;
                    case "green":
                        searchGreen();
                        break;

                    default:
                        //Werte bei denen keine Farbe gefunden werden kann
                        hsv_min = new Scalar(1, 1, 1, 0);
                        hsv_max = new Scalar(0, 0, 0, 0);
                        hsv_min2 = new Scalar(1, 1, 1, 0);
                        hsv_max2 = new Scalar(0, 0, 0, 0);
                        break;

                }
                //Legt das Die Matrixen auf die jeweiligen AWT Bildramen
                panel1.setimagewithMat(webcam_image);
                panel2.setimagewithMat(hsv_image);
                distance.convertTo(distance, CvType.CV_8UC1);
                frame1.repaint();
                frame2.repaint();

            } else
            {
                System.out.println(" --(!) No captured frame -- Break!");

            }

        }
    }

       /**
     * Verändert die hsv Variablen so das sie auf die Rotefabe zutreffen grenzt
     * mit X und Y den suchbereich auf dem Bild ein Die Farb Scalars sind auf
     * ein leuchtenden Weiss eingestellt so dass das leuchten der Lampe
     * detektiert werden kann. Die suche wird nur durch die Position
     * eingeschränkt.
     */
    public void searchRed()
    {
        //Werte für Rot nicht leuchtend
        /*
         hsv_min = new Scalar(0, 80, 62, 0);
         hsv_max = new Scalar(2, 255, 255, 0);
         hsv_min2 = new Scalar(175, 180, 14, 0);
         hsv_max2 = new Scalar(179, 255, 235, 0);
         */

        //Werte für Licht
        hsv_min = new Scalar(0, 0, 160, 0);
        hsv_max = new Scalar(255, 55, 255, 0);
        hsv_min2 = new Scalar(0, 0, 160, 0);
        hsv_max2 = new Scalar(255, 55, 255, 0);

        //Örtliche begrenzung im Bild wo nach der Farbe gesucht werden soll
        if (onDS == true)
        {
            startXMin = 450;
            startXMax = 560;
            startYMin = 80;
            startYMax = 170;
            endXMin = 450;
            endXMax = 560;
            endYMin = 80;
            endYMax = 170;
        } else
        {
            startXMin = 260;
            startXMax = 380;
            startYMin = 60;
            startYMax = 180;
            endXMin = 260;
            endXMax = 380;
            endYMin = 60;
            endYMax = 180;
        }

        //suche nach Links verschieben
        if (searchLeft == true)
        {
            startXMin = startXMin - 40;
            startXMax = startXMax - 40;
            endXMin = endXMin - 40;
            endXMax = endXMax - 40;
        }

        //suche nach Rechts verschiben
        if (searchRight == true)
        {
            startXMin = startXMin + 40;
            startXMax = startXMax + 40;
            endXMin = endXMin + 40;
            endXMax = endXMax + 40;
        }

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 30);
        redDetected = false;
        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {
                redDetected = true;

            }

        }

    }

    /**
     * Verändert die hsv Variablen so das sie auf die Orangefabe zutreffen
     * grenzt mit X und Y den suchbereich auf dem Bild ein Die Farb Scalars sind
     * auf ein leuchtenden Weiss eingestellt so dass das leuchten der Lampe
     * detektiert werden kann. Die suche wird nur durch die Position
     * eingeschränkt.
     */
    public void searchOrange()
    {
        //Werte für Orange nicht leuchtend
        /*
         hsv_min = new Scalar(3, 140, 100, 0);
         hsv_max = new Scalar(20, 255, 255, 0);
         hsv_min2 = new Scalar(22, 100, 100, 0);
         hsv_max2 = new Scalar(33, 255, 255, 0);
         */

        //Werte für Licht
        hsv_min = new Scalar(0, 0, 160, 0);
        hsv_max = new Scalar(255, 55, 255, 0);
        hsv_min2 = new Scalar(0, 0, 160, 0);
        hsv_max2 = new Scalar(255, 55, 255, 0);

        //Örtliche begrenzung im Bild wo nach der Farbe gesucht werden soll
        if (onDS == true)
        {
            startXMin = 450;
            startXMax = 560;
            startYMin = 200;
            startYMax = 300;
            endXMin = 450;
            endXMax = 560;
            endYMin = 200;
            endYMax = 300;
        } else
        {
            startXMin = 270;
            startXMax = 360;
            startYMin = 220;
            startYMax = 280;
            endXMin = 270;
            endXMax = 360;
            endYMin = 220;
            endYMax = 280;
        }
        
        //suche nach Links verschieben
        if (searchLeft == true)
        {
            startXMin = startXMin - 40;
            startXMax = startXMax - 40;
            endXMin = endXMin - 40;
            endXMax = endXMax - 40;
        }
        
        //suche nach Rechts verschiben
        if (searchRight == true)
        {
            startXMin = startXMin + 40;
            startXMax = startXMax + 40;
            endXMin = endXMin + 40;
            endXMax = endXMax + 40;
        }

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 30);
        orangeDetected = false;
        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {
                orangeDetected = true;

            }

        }
    }

    /**
     * Verändert die hsv Variablen so das sie auf die Grünefabe zutreffen grenzt
     * mit X und Y den suchbereich auf dem Bild ein Die Farb Scalars sind auf
     * ein leuchtenden Weiss eingestellt so dass das leuchten der Lampe
     * detektiert werden kann. Die suche wird nur durch die Position
     * eingeschränkt.
     */
    public void searchGreen()
    {
        //Werte für Grün nicht Leuchtnend
        /*
         hsv_min = new Scalar(52, 62, 43, 0);
         hsv_max = new Scalar(95, 146, 174, 0);
         hsv_min2 = new Scalar(38, 11, 0, 0);
         hsv_max2 = new Scalar(79, 255, 103, 0);
         */

        //Werte für Licht
        hsv_min = new Scalar(0, 0, 160, 0);
        hsv_max = new Scalar(255, 55, 255, 0);
        hsv_min2 = new Scalar(0, 0, 160, 0);
        hsv_max2 = new Scalar(255, 55, 255, 0);

        if (onDS == true)
        {
            startXMin = 450;
            startXMax = 560;
            startYMin = 320;
            startYMax = 420;
            endXMin = 450;
            endXMax = 560;
            endYMin = 320;
            endYMax = 420;
        } else
        {
            //Örtliche begrenzung im Bild wo nach der Farbe gesucht werden soll
            startXMin = 270;
            startXMax = 360;
            startYMin = 320;
            startYMax = 420;
            endXMin = 270;
            endXMax = 360;
            endYMin = 320;
            endYMax = 420;

        }

        //suche nach Links verschieben
        if (searchLeft == true)
        {
            startXMin = startXMin - 40;
            startXMax = startXMax - 40;
            endXMin = endXMin - 40;
            endXMax = endXMax - 40;
        }
        //suche nach Rechts verschiben
        if (searchRight == true)
        {
            startXMin = startXMin + 40;
            startXMax = startXMax + 40;
            endXMin = endXMin + 40;
            endXMax = endXMax + 40;
        }

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 30);
        greenDetected = false;
        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {
                greenDetected = true;

            }

        }
    }
    {   /*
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
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 30);
        greenDetected = false;
        //zeichne Linien auf das Bild
        for (int i = 0; i < lines.cols(); i++)
        {
            double[] val = lines.get(0, i);

            //eingrenzung der Lampen Position
            if (val[0] > startXMin && val[0] < startXMax && val[1] > startYMin && val[1] < startYMax && val[2] > endXMin && val[2] < endXMax && val[3] > endYMin && val[3] < endYMax)

            {
                greenDetected = true;

            }

        }
    }

    /**
     * In dieser Methode wird die anzahl der zu überprüfenden Bilder gehandhabt
     * Jede Farbe wird gleich oft überprüft Der Vorgang des überprüfens läuft
     * nacheinender ab
     * @throws java.lang.InterruptedException
     */
    public void controll() throws InterruptedException
    {
        //Rot überprüfen

        if (trackCount <= ANZCOUNTS)
        {
            colorToTrack = "red";
            
            if (redDetected)
            {
                countRed++;
            }

        } //Orange überprüfen
        else if (trackCount >= ANZCOUNTS + 1 && trackCount <= 2 * ANZCOUNTS)
        {
            colorToTrack = "orange";
           
            if (orangeDetected)
            {
                countOrange++;
            }

        } //Grün überprüfen
        else if (trackCount >= 2 * ANZCOUNTS + 1 && trackCount <= 3 * ANZCOUNTS)
        {
            colorToTrack = "green";
            
            if (greenDetected)
            {
                countGreen++;
            }

        } else if (trackCount >= 3 * ANZCOUNTS + 1)
        {
           
            //auswertung der erfassten Farbresultate
            //colorAnalyze();
            //auswerten von Licht
            lightAnalyze();

            if (l1.greenOn == false && l1.orangeOn == false && l1.redOn == false)
            {
                colorToTrack = "red";
                trackCount = 1;
                countRed = 0;
                countOrange = 0;
                countGreen = 0;

                if (searchMiddle == true)
                {
                    searchMiddle = false;
                    searchLeft = true;
                    searchRight = false;
                }
                if (searchLeft == true)
                {
                    searchMiddle = false;
                    searchLeft = false;
                    searchRight = true;
                } else
                {

                    //sende das Lampen Objekt auf den Broker
                    mqttSend();
                    //schliessen der verbindung
                    terminateDetection();

                }
            } else
            {
                //sende das Lampen Objekt auf den Broker
                mqttSend();

                terminateDetection();
            }
        }
    
    }

     public void terminateDetection() throws InterruptedException
    {

        Thread.sleep(1000);
        capture.release();

        Thread.sleep(1000);
        // Vorbereitet falls ein eigener Scheduler benötigt wird da wir öfter Probleme mit den devices haben
        scheduler.shutdownNow();
        //zurücksetzen aller im Überprüfungszyklus relevanten Variabel
        colorToTrack = "red";
        trackCount = 1;
        countRed = 0;
        countOrange = 0;
        countGreen = 0;
        startDetection = false;
    }
    
    /**
     * Hilfslinien zum einfachern ermitteln der genauen Position der zu
     * ermittelnden Farbe
     */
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
 public void lightAnalyze()
    {       
        System.out.println("Start analyze");
        //===Rot überprüfung===

        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countRed >= ANZCOUNTS / 2 + COUNTTOLLERANZ)
        {
            l1.setRedOn(true);
            l1.setRedFlashing(false);

            // Bereich in dem die Lampe Blinkt
        } else if (countRed >= ANZCOUNTS / 2 - COUNTTOLLERANZ && countRed < ANZCOUNTS / 2 + COUNTTOLLERANZ)
        {
            l1.setRedOn(false);
            l1.setRedFlashing(true);

            //Bereich wo die Lampe leuchtet 
        } else if (countRed < ANZCOUNTS / 2 - COUNTTOLLERANZ )
        {
            l1.setRedOn(false);
            l1.setRedFlashing(false);
        }

        //===Orange überprüfung==
        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countOrange >= ANZCOUNTS / 2 +COUNTTOLLERANZ)
        {
            l1.setOrangeOn(true);
            l1.setOrangeFlashing(false);

            // Bereich in dem die Lampe Blinkt
        } else if (countOrange >= ANZCOUNTS / 2 - COUNTTOLLERANZ && countOrange < ANZCOUNTS / 2 +COUNTTOLLERANZ)
        {
            l1.setOrangeOn(false);
            l1.setOrangeFlashing(true);

            //Bereich wo die Lampe leuchtet 
        } else if (countOrange < ANZCOUNTS / 2 - COUNTTOLLERANZ)
        {
            l1.setOrangeOn(false);
            l1.setOrangeFlashing(false);
        }

        //===Grün überprüfung==
        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countGreen >= ANZCOUNTS / 2 + COUNTTOLLERANZ)
        {
            l1.setGreenOn(true);
            l1.setGreenFlashing(false);

            // Bereich in dem die Lampe Blinkt
        }  else if (countGreen >= ANZCOUNTS / 2 - COUNTTOLLERANZ && countGreen < ANZCOUNTS / 2 + COUNTTOLLERANZ)
        {
            l1.setGreenOn(false);
            l1.setGreenFlashing(true);

            //Bereich wo die Lampe leuchtet 
        } else if (countGreen < ANZCOUNTS / 2 - COUNTTOLLERANZ)
        {
            l1.setGreenOn(false);
            l1.setGreenFlashing(false);
        }
        System.out.println("red: " + countRed + "  orange: " + countOrange + "  green: " + countGreen);
        System.out.println(l1.toString());

    }

    /**
     * Auswertung der Gefundenen Farben Je nach anzahl kann ermittelt werden ob
     * die Lampe Leuchtet, Blinkt oder aus ist Ist kein Licht an so wird die
     * Variabel hochgezählt
     */
    public void colorAnalyze()
    {
        //Rot überprüfung
        if (countRed >= ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setRedOn(false);
            l1.setRedFlashing(false);
        } else if (countRed >= ANZCOUNTS / 2 && countRed < ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setRedOn(false);
            l1.setRedFlashing(true);
        } else if (countRed < ANZCOUNTS / 2)
        {
            l1.setRedOn(true);
            l1.setRedFlashing(false);
        }

        //Orange überprüfung
        if (countOrange >= ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setOrangeOn(false);
            l1.setOrangeFlashing(false);

        } else if (countOrange >= ANZCOUNTS / 2 && countOrange < ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setOrangeOn(false);
            l1.setOrangeFlashing(true);
        } else if (countOrange < ANZCOUNTS / 2)
        {
            l1.setOrangeOn(true);
            l1.setOrangeFlashing(false);
        }

        //Grün überprüfung
        if (countGreen >= ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setGreenOn(false);
            l1.setGreenFlashing(false);
        } else if (countGreen >= ANZCOUNTS / 2 && countGreen < ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setGreenOn(false);
            l1.setGreenFlashing(true);
        } else if (countGreen < ANZCOUNTS / 2)
        {
            l1.setGreenOn(true);
            l1.setGreenFlashing(false);
        }

        System.out.println(l1.toString());
    }

    public void mqttSend()
    {
        try
        {
            mqtt.send("/robo/local/cam/ColorTracking", l1);
        } catch (MqttException ex)
        {

        }
    }

    @Override
    public void update(Observable o, Object arg)
    {
    }

    @Override
    public void run()
    {

        try
        {
            trackColor();
            controll();
            trackCount++;
            
        } catch (InterruptedException ex)
        {
            
        }

    }

    public static void main(String arg[])
    {
        
        ColorDetectionTester s1 = new ColorDetectionTester();

    }

}
