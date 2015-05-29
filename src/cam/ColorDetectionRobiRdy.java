package cam;

import cam.colorDetection.Lamps;
import comm.MqttCom;
import java.util.ArrayList;
import java.util.List;
import java.util.Observable;
import java.util.Observer;
import main.Main;

import org.eclipse.paho.client.mqttv3.MqttException;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.highgui.*;
import org.opencv.imgproc.*;
import org.opencv.core.CvType;



public class ColorDetectionRobiRdy implements Observer, Runnable
{

    Thread t1 = new Thread(this);
    MqttCom mqtt;
    VideoCapture capture;

    Mat array255;
    List<Mat> lhsv = new ArrayList<>(3);
    Mat distance;
    double[] data = new double[3];

   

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
    int trackCount = 0;
    //Anzahl wie oft jede Farbe gesucht wird
    int ANZCOUNTS = 20;
    //Tolleranz wie oft die Farbe nicht erkannt werden darf so dass sie immernoch als nicht leuchtend zählt
    int COUNTTOLLERANZ = 4;
    //Zähler wie oft eine Farbe nicht gefunden wird
    int countRed, countOrange, countGreen;

    public ColorDetectionRobiRdy()
    {
       

        mqtt = new MqttCom("tcp://"+Main.cfg.robotIp+":1883", "ColorTracking");
        
        //-- 2. Read the video stream  
        capture = new VideoCapture(0);
        //capture.set(15, 30);
        webcam_image = new Mat();
        hsv_image = new Mat();
        thresholded = new Mat();
        thresholded2 = new Mat();
        capture.read(webcam_image);
       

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
                
               

                // wählt aus welche Farbe gesucht werden soll und startet danach die jeweilige suche
                switch (colorToTrack)
                {
                    case "red":
                        surchRed();
                        break;
                    case "orange":
                        surchOrange();
                        break;
                    case "green":
                        surchGreen();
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
                

            } else
            {
                System.out.println(" --(!) No captured frame -- Break!");

            }

        }
    }

    /**
     * Verändert die hsv Variablen so das sie auf die Rotefabe zutreffen grenzt
     * mit X und Y den suchbereich auf dem Bild ein
     */
    public void surchRed()
    {
        hsv_min = new Scalar(0, 80, 62, 0);
        hsv_max = new Scalar(2, 255, 255, 0);
        hsv_min2 = new Scalar(175, 180, 14, 0);
        hsv_max2 = new Scalar(179, 255, 235, 0);

        startXMin = 400;
        startXMax = 480;
        startYMin = 200;
        startYMax = 240;
        endXMin = 400;
        endXMax = 480;
        endYMin = 200;
        endYMax = 240;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 8);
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
     * grenzt mit X und Y den suchbereich auf dem Bild ein
     */
    public void surchOrange()
    {
        hsv_min = new Scalar(3, 140, 100, 0);
        hsv_max = new Scalar(20, 255, 255, 0);
        hsv_min2 = new Scalar(22, 100, 100, 0);
        hsv_max2 = new Scalar(33, 255, 255, 0);

        startXMin = 400;
        startXMax = 480;
        startYMin = 200;
        startYMax = 280;
        endXMin = 400;
        endXMax = 480;
        endYMin = 240;
        endYMax = 280;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 8);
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
     * mit X und Y den suchbereich auf dem Bild ein
     */
    public void surchGreen()
    {
        hsv_min = new Scalar(52, 62, 43, 0);
        hsv_max = new Scalar(95, 146, 174, 0);
        hsv_min2 = new Scalar(38, 11, 0, 0);
        hsv_max2 = new Scalar(79, 255, 103, 0);

        startXMin = 400;
        startXMax = 480;
        startYMin = 250;
        startYMax = 300;
        endXMin = 400;
        endXMax = 480;
        endYMin = 250;
        endYMax = 300;

        // suchen der Linien
        Mat lines = new Mat();
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 20, 2, 8);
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
     */
    public void controll()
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
            //auswertung der erfassten Resultate
            colorAnalyze();
           mqttSend();
            //schliessen des Threads
            Thread.currentThread().interrupt();
            t1.interrupt();
            t1.stop();
        }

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

        System.out.println("Green shine  " + l1.isGreenOn());
        System.out.println("Orange shine  " + l1.isOrangeOn());
        System.out.println("Red shine  " + l1.isRedOn());
        System.out.println("Red blink  " + l1.isRedFlashing());
        System.out.println(countRed + "  " + countOrange + "  " + countGreen + "  ");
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
        while (true)
        {
            try
            {
                Thread.sleep(25);
            } catch (InterruptedException ex)
            {

            }
            trackColor();
            controll();
            trackCount++;
        }
    }

    public static void main(String arg[])
    {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);
        ColorDetectionRobiRdy s1 = new ColorDetectionRobiRdy();
        s1.t1.start();
        return;
    }

}
