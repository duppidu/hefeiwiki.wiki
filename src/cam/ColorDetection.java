package cam;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Observable;
import java.util.Observer;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;

import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.highgui.*;
import org.opencv.imgproc.*;

/**
 * In dieser Klasse wird mit Hilfe der OpenCV Bibliothek die Lampensäule auf
 * Leuchten überprüft. Die Lampe kann 3 zustände aufweisen leuchten, blinken
 * oder sie kann aus sein. Nach der überprüfung wird das Lampen Objekt an den
 * Broker gesendet.
 *
 * @author thomas.duppenthaler
 */
public class ColorDetection implements Observer, Runnable, MqttCallback
{

    private ScheduledExecutorService scheduler;
    //Client vom MQTT
    MqttClient mqttClient;

    //Nachricht an den Broker
    MqttMessage message;

    //Brokerpfad
    private final String pathMqtt = "/robo/local/cam/color";
//Tag Pfad

    private final String pathTag = "/robo/local/cam/tag";

    //Broker IP
    private final String ipMqttLocal = "tcp://" + StartUp.cfg.robotIp + ":1883";

    //Username
    private final String mqttUser = "ColorDetection";

    //Kamerabild nehmen
    VideoCapture capture;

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
    public static final int ANZCOUNTS = 41;

    //Tolleranz wie oft die Farbe nicht erkannt werden darf so dass sie immernoch als nicht leuchtend zählt
    public static final int COUNTTOLLERANZ = 15;

    //Zähler wie oft eine Farbe nicht gefunden wird
    int countRed = 0, countOrange = 0, countGreen = 0;

    //startet die Lampen detektierung
    boolean startDetection = true;

    //DS 
    boolean onDS = false;

    //Richtung der dedektierung
    boolean searchLeft = false,
            searchRight = false;

    int stateCount = 1;

    /**
     * Konstruktor der das Programm automatisch beim instanzieren startet
     *
     * @throws MqttException
     * @throws InterruptedException
     */
    public ColorDetection() throws MqttException, InterruptedException
    {

        //Laden der OpenCV Libary
        System.out.println("lade lib");
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);

        //Startet die verbindung zum Broker auf die Robotino IP
        System.out.println("start mqtt");
        mqttClient = new MqttClient(ipMqttLocal, mqttUser);

        //connectet zum Broker
        System.out.println("start connecting");
        mqttClient.connect();

        //wartezeit um sicherzugehen das die Connection besteht
        Thread.sleep(500);

        //Einschreiben auf das Broker-Topic "/robo/local/cam/color" um Meldungen auf diesem zu erhalten
        System.out.println("subscribe");
        mqttClient.subscribe(pathMqtt);

        // Tag Path
        mqttClient.subscribe(pathTag);

        //die Rückmeldung soll in dieser Klasse erhalten werden
        mqttClient.setCallback(this);

        //Matrixen
        webcam_image = new Mat();
        hsv_image = new Mat();
        thresholded = new Mat();
        thresholded2 = new Mat();

        // Schieber werte in anderem Frame    
        hsv_min = new Scalar(1, 1, 1, 0);
        hsv_max = new Scalar(0, 0, 0, 0);
        hsv_min2 = new Scalar(1, 1, 1, 0);
        hsv_max2 = new Scalar(0, 0, 0, 0);

        //nehem des Video Streams 
        System.out.println("take Video Capture");
        capture = new VideoCapture(1);

        //Erstellen eines eigenen schedulers da dieser Programmteil seperat in einem Jar gestartet wird.
        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(this, 1000, 50, TimeUnit.MILLISECONDS);

        //===================================================================================
        //Da das Programm in einem Seperaten Jar gestartet wird funktioniert dies nicht
        //===================================================================================
        //Startet einen Scheduler aus dem Scheduler Pool in der Main Klasse 
        //und gibt diesem die Werte so das er am Anfang 1 Sekunde wartet und nach diesem alle 50ms aufgerufen wird
        // Main.exSrv.scheduleAtFixedRate(this, 1000, 50, TimeUnit.MILLISECONDS);
        System.out.println("ColorDetection inizialisiert");

    }

    /**
     * Methode zum Beenden der ColorDetection
     *
     * @throws InterruptedException
     */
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
     * In trackColor wird mit den vorgegebenen Farben nach Konturen gesucht.
     * zuerst wird auf dem RGB Bild(das normale) mit den Werten der hsv_min und
     * hsv_max gesucht danach wird auf dem HSV Konvertierten Bild mit den Werten
     * hsv_min2 und hsv_max2 gesucht Wenn eine Farbe auf beiden Bidlern gefunden
     * wird wird sie durch das Programm dedektiert.
     *
     */
    private void trackColor()
    {
        // überprüfung ob auf das Cam-Bild zugegriffen werden kann
        if (capture.isOpened())
        {
            //nimmt das aktuelle Webcam Bild
            capture.read(webcam_image);

            if (!webcam_image.empty())
            {

                //Konvertiert das normale Webcamp-Bild von BGR in ein HSV Bild und schreibt dieses in die hsv_image matrix
                Imgproc.cvtColor(webcam_image, hsv_image, Imgproc.COLOR_BGR2HSV);

                //überprüft ob das Bild in der Farbskala platz hat
                Core.inRange(hsv_image, hsv_min, hsv_max, thresholded);
                Core.inRange(hsv_image, hsv_min2, hsv_max2, thresholded2);

                Core.bitwise_or(thresholded, thresholded2, thresholded);

                Imgproc.erode(thresholded, thresholded, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new Size(8, 8)));
                Imgproc.dilate(thresholded, thresholded, Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new Size(8, 8)));

                Imgproc.GaussianBlur(thresholded, thresholded, new Size(9, 9), 0, 0);

                //Konturen Array
                List<MatOfPoint> contours = new ArrayList<>();

                //Findet und zeigt die Konturen der jeweiligen Farbe an
                Imgproc.findContours(thresholded, contours, thresholded2, Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);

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
        hsv_min = new Scalar(0, 0, 250, 0);
        hsv_max = new Scalar(255, 100, 255, 0);
        hsv_min2 = new Scalar(0, 0, 250, 0);
        hsv_max2 = new Scalar(255, 100, 255, 0);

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
            startXMin = 240;
            startXMax = 400;
            startYMin = 30;
            startYMax = 180;
            endXMin = 240;
            endXMax = 4000;
            endYMin = 30;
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
        hsv_max = new Scalar(255, 110, 255, 0);
        hsv_min2 = new Scalar(0, 0, 160, 0);
        hsv_max2 = new Scalar(255, 110, 255, 0);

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
            startXMin = 260;
            startXMax = 370;
            startYMin = 220;
            startYMax = 290;
            endXMin = 260;
            endXMax = 370;
            endYMin = 220;
            endYMax = 290;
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
        Imgproc.HoughLinesP(thresholded, lines, 1, 2 * Math.PI / 180, 30, 2, 30);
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
        hsv_min = new Scalar(0, 0, 250, 0);
        hsv_max = new Scalar(255, 100, 255, 0);
        hsv_min2 = new Scalar(0, 0, 250, 0);
        hsv_max2 = new Scalar(255, 100, 255, 0);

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

    /**
     * In dieser Methode wird die Anzahl der zu überprüfenden Bilder gehandhabt
     * Jede Farbe wird gleich oft überprüft Der Vorgang des überprüfens läuft
     * nacheinender ab
     *
     * @throws java.io.IOException
     * @throws java.lang.InterruptedException
     */
    public void controll() throws IOException, InterruptedException
    {

        if (trackCount == 1)
        {
            System.out.println("ColorDetection Started");

            //Schreibt den Video Stream in eine Matrix    
            //somit wird ersichtlich ob die Kamera läuft da sie dan zu leuchten beginnt
            capture.read(webcam_image);

            // wichtiges delay da unter Linux die Kamera erst noch fokusieren muss
            Thread.sleep(5000);

        }

        //Rot überprüfen
        if (trackCount <= ANZCOUNTS)
        {
            colorToTrack = "red";

            System.out.println(trackCount + "  Red");
            if (redDetected)
            {
                countRed++;
            }

        } //Orange überprüfen
        else if (trackCount >= ANZCOUNTS + 1 && trackCount <= 2 * ANZCOUNTS)
        {
            colorToTrack = "orange";
            System.out.println(trackCount + "  Orange");
            if (orangeDetected)
            {
                countOrange++;
            }

        } //Grün überprüfen
        else if (trackCount >= 2 * ANZCOUNTS + 1 && trackCount <= 3 * ANZCOUNTS)
        {
            colorToTrack = "green";
            System.out.println(trackCount + "  Green");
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

            // Falls der Zustand mit 3 mal False eintrifft wird die Dedektierung erneut gestartet und die Bereichsparameter "startXMin Max und endXMin Max" nach links verschoben
            //Falls dann nochmals das selbe eintrifft wird die suche nach rechts verschoben
            if (l1.greenOn == false && l1.orangeOn == false && l1.redOn == false)
            {
                //Zurücksetzen aller Suchresultate und Zählern
                colorToTrack = "red";
                trackCount = 1;
                countRed = 0;
                countOrange = 0;
                countGreen = 0;
                switch (stateCount)
                {
                    // Suche nach links verschieben
                    case 1:
                        searchLeft = true;
                        searchRight = false;
                        break;
                    case 2:
                        //Suche nach rechts verschieben
                        searchLeft = false;
                        searchRight = true;
                        break;
                    case 3:
                        //sende das Lampen Objekt auf den Broker
                        mqttSend();
                        //schliessen der verbindung
                        terminateDetection();

                        break;

                }

                stateCount++;
            } else
            {
                //sende das Lampen Objekt auf den Broker
                mqttSend();

                terminateDetection();
            }

        }

    }

    /**
     * Auswertung der Gefundenen Farben. Je nach anzahl kann ermittelt werden ob
     * die Lampe Leuchtet, Blinkt oder aus ist. Ist Licht an, so wird die
     * Variabel hochgezählt
     */
    public void lightAnalyze()
    {

        //Auskommentiert da in der Explophase das blinken nicht dedektiert werden muss
        //================================================================================================================================================

        /*
         System.out.println("start analyze");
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
         } else if (countRed < ANZCOUNTS / 2 - COUNTTOLLERANZ)
         {
         l1.setRedOn(false);
         l1.setRedFlashing(false);
         }

         //===Orange überprüfung==
         //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
         if (countOrange >= ANZCOUNTS / 2 + COUNTTOLLERANZ)
         {
         l1.setOrangeOn(true);
         l1.setOrangeFlashing(false);

         // Bereich in dem die Lampe Blinkt
         } else if (countOrange >= ANZCOUNTS / 2 - COUNTTOLLERANZ && countOrange < ANZCOUNTS / 2 + COUNTTOLLERANZ)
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
         } else if (countGreen >= ANZCOUNTS / 2 - COUNTTOLLERANZ && countGreen < ANZCOUNTS / 2 + COUNTTOLLERANZ)
         {
         l1.setGreenOn(false);
         l1.setGreenFlashing(true);

         //Bereich wo die Lampe leuchtet 
         } else if (countGreen < ANZCOUNTS / 2 - COUNTTOLLERANZ)
         {
         l1.setGreenOn(false);
         l1.setGreenFlashing(false);
         }

         //Ausgabe der Resultate in Konsole
         System.out.println("red: " + countRed + "  orange: " + countOrange + "  green: " + countGreen);
         System.out.println(l1.toString());
         */
        //================================================================================================================================================
        // Hier wurde das Blinken auskommentiert und die anzahl der dedektierten Farben den Lichtverhältnissen am Cup angepasst
        System.out.println("start analyze");
        //===Rot überprüfung===

        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countRed >= 30)
        {
            l1.setRedOn(true);
            l1.setRedFlashing(false);

            // Bereich in dem die Lampe Blinkt
        } //Bereich wo die Lampe leuchtet 
        else if (countRed < 30)
        {
            l1.setRedOn(false);
            l1.setRedFlashing(false);
        }

        //===Orange überprüfung==
        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countOrange >= 20)
        {
            l1.setOrangeOn(true);
            l1.setOrangeFlashing(false);

            // Bereich in dem die Lampe Blinkt
        } //Bereich wo die Lampe leuchtet 
        else if (countOrange < 20)
        {
            l1.setOrangeOn(false);
            l1.setOrangeFlashing(false);
        }

        //===Grün überprüfung==
        //wenn die Anzahl der entdeckten Farbe grösser als die Gesammtanzahl minus die Toleranz ist leuchtet die Frabe nicht
        if (countGreen >= ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setGreenOn(true);
            l1.setGreenFlashing(false);

            // Bereich in dem die Lampe Blinkt
        } //Bereich wo die Lampe leuchtet 
        else if (countGreen < ANZCOUNTS - COUNTTOLLERANZ)
        {
            l1.setGreenOn(false);
            l1.setGreenFlashing(false);
        }

        //Ausgabe der Resultate in Konsole
        System.out.println("red: " + countRed + "  orange: " + countOrange + "  green: " + countGreen);
        System.out.println(l1.toString());
    }

    /**
     * Auswertung der Gefundenen Farben Je nach anzahl kann ermittelt werden ob
     * die Lampe Leuchtet, Blinkt oder aus ist Ist kein Licht an so wird die
     * Variabel hochgezählt
     */
    /*
     =================================================================================================================
     Es wurde entschieden das nur nach Leuchten gesucht wird darum wurde die Farbüberprüfung auskommentiert
     =================================================================================================================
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
     //Ausgabe der Resultate in Konsole
     System.out.println("red: " + countRed + "  orange: " + countOrange + "  green: " + countGreen);
     System.out.println(l1.toString());
     }
     */
    /**
     * Methode zum Senden eines Lampen Objektes an den Broker Die Lampe wird
     * zuerst in ein für den Broker gut verarbeitbares Format konvertiert einen
     * sogenannten ByteStream. Dieser ByteStream wird dan auf den Broker
     * gesendet
     *
     * @throws IOException
     * @throws InterruptedException
     */
    public void mqttSend() throws IOException, InterruptedException
    {
        System.out.println("Send Lamp status to MQTT Brooker...");

        {

            message = new MqttMessage();
            ObjectOutputStream o = null;
            try
            {
                //wandelt das Lampen Objekt L1 in einen ByteArray so das man es über den Broker schicken kann
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                o = new ObjectOutputStream(b);
                o.writeObject(l1);
                message.setPayload(b.toByteArray());

                //connectet auf den Broker
                //überprüfung ob die connetion besteht
                if (mqttClient.isConnected())
                {
                    //sendet des Objekt an den Broker
                    System.out.println("send to topic");
                    mqttClient.publish(pathMqtt, message);
                    try
                    {
                        Thread.sleep(500);
                    } catch (InterruptedException ex)
                    {
                        Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                    }

                    //disconnected vom Broker
                    mqttClient.disconnect();
                    Thread.sleep(500);
                    //schliesst die verbindung mit dem Broker
                    mqttClient.close();

                    mqttSend();
                } else
                {
                    System.out.println("nocon");
                }
            } catch (MqttException ex)
            {
                System.out.println("Error MQTT Send!");
            }
        }
    }
/**
 * Update Methode des Callbacks 
 * Wird nicht verwendent
 * @param o Observable
 * @param arg Object
 */
    @Override
    public void update(Observable o, Object arg)
    {
    }

    /**
     * Diese Methode wird immerwieder aufgerufen fals kein start erhalten wurde
     * wird im else Fall 1 Sekunde pausiert
     */
    @Override
    public void run()
    {
        //Startet die Licht Detektierung
        if (startDetection == true)
        {
            try
            {
                controll();
                trackCount++;
                trackColor();

            } catch (IOException ex)
            {
                System.out.println("error");
            } catch (InterruptedException ex)
            {

            }
        } else
        {

        }
    }

 

    /**
     * Wird aufgerufen wenn die Verbindung zum Broker verloren geht
     *
     * @param thrwbl Throwable
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        System.out.println("connection Lost");
    }

    /**
     * Wird aufgerufen sobald eine Mitteilung auf dem Topic
     * /robo/local/cam/color eine Mitteilung eintrift Wenn der inhalt der
     * Message ein String mit dem Wert "start" ist wird die Überprüfung
     * gestartet
     *
     * @param topic eingeschriebenes Topic
     * @param message Brocker Nachricht
     */
    @Override
    public void messageArrived(String topic, MqttMessage message)
    {
        System.out.println("msg");
/*
        =============================================================================================================
        Methode die verwendet werden kann um das Programm über  eine Broker message zu starten
        Wird nicht verwendet das das Programm in sich geschlossen in einem Seperaten Jar läuft
        =============================================================================================================
        if (topic.equals(pathMqtt))
        {
            if (message.toString().equals("start"))
            {
                startDetection = true;
                System.out.println("Start Detection");
            }
        }
*/
        if (topic.equals(pathTag))
        {
            if (message.toString().equals("81") || message.toString().equals("82") || message.toString().equals("49") || message.toString().equals("50"))
            {
                onDS = true;
                System.out.println("Start Detection");
            }
        }
    }

    /**
     * Trifft ein wenn etwas erfolgreich gesendet wurde
     *
     * @param imdt Token
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        System.out.println("deliveryComplete");
    }

    public static void main(String arg[]) throws MqttException, InterruptedException
    {
        ColorDetection s1 = new ColorDetection();
        //s1.startDetection = true;
    }
}
