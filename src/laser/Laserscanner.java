/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package laser;

import comm.MqttCom;
import drive.Coord;
import static drive.Drive.actual;
import laser.laserScanner.ILaserscanner;
import laser.laserScanner.ILaserscannerListener;
import laser.laserScanner.ILaserscannerMeasurementData;
import laser.laserScanner.ILaserscannerOperator;
import laser.laserScanner.LaserscannerStateException;
import laser.laserScanner.tim55x.TiM55x;
import laser.laserScanner.tim55x.communication.CommunicationNotRunningException;
import laser.scandatahandling.IScanData;
import laser.scandatahandling.IScanReflectionData;
import laser.scandatahandling.coordinates.CoordinatesCalculater;
import laser.scandatahandling.coordinates.CoordinatesScandata;
import laser.scandatahandling.filters.AverageFilter;
import laser.scandatahandling.filters.MinNumberReflectionsFilter;
import laser.scandatahandling.filters.ThresholdValueFilter;
import laser.scandatahandling.lineExtraction.ExtractedLine;
import laser.scandatahandling.lineExtraction.LineExtracter;
import laser.scandatahandling.scandata.ScandataFactory;
import fieldcommander.Zones;
import java.awt.Point;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 * Diese Klasse vereint die wichtigsten Funktionen des gesamten laser packages.
 * Die Klasse ist Singleton. Das heisst sie existiert nur einmal, kann aber mit
 * mehreren Objekten kommunizieren. Die Klasse läuft nicht in einem eigenen Thread.
 * 
 * @author Michael Johner
 */
public class Laserscanner implements ILaserscannerListener, ILaserscannerOperator, MqttCallback
{
    //Die Klasse wird Singleton gemacht
    private static final Laserscanner INSTANCE = new Laserscanner();

    /**
     * Methode zum Aufrufen der SingletonKlasse
     *
     * @return die Instanz der Klasse
     */
    public static Laserscanner getINSTANCE()
    {
        return INSTANCE;
    }
    
    // Laserspezifisch
    private LineExtracter le1 = new LineExtracter(80); //Instanzierung des Lineextracters mit Übergabe der Toleranz im Konstruktor. Für allgemeine Objekterkennung im Feld.
    private LineExtracter le2 = new LineExtracter(100); //Instanzierung des Lineextracters mit Übergabe der Toleranz im Konstruktor. Für die Maschinenerkennung im Feld.
    private AverageFilter averageFilter;
    private ThresholdValueFilter thresholdValueFilter;
    private List<IScanReflectionData> calculatedAverage;
    private ILaserscanner tim;
    private List<CoordinatesScandata> coordinates;
    
    // Diverses
    private Zones zo = new Zones();
    private Point targetPoint, middlePoint; //targetPoint = Punkt, welcher der Robotino als Ziel vor der Maschine hat. middlePoint = Mittelpunkt der erkannten Fläche der Maschine.
    private int[] distances;
    private int laserShift;             //Verschiebung des Lasers vom Mittelpunkt des Robotinos
    private String laserIp, actZone;
    
    // Brokerspezifisch
    private MqttCom mqttLocal;
    private final String PATHACTZONE = "/robo/local/explo/newjob";
    private final String BROKERLOCIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String CLIENTID = "Laserscanner";

    /**
     * Konstruktor. Verbindung zum Laser und zum Broker wird aufgebaut
     * und die Verschiebung des Lasers aus dem File ausgelesen.
     */
    private Laserscanner()
    {
        laserIp = StartUp.cfg.laserIp;
        targetPoint = new Point();
        middlePoint = new Point();
        try
        {
            this.averageFilter = new AverageFilter(10, true);
            Properties prop = new Properties();

            tim = new TiM55x(this, this, laserIp, 2112);
            System.out.println("Laser found and connected");
            Thread.sleep(200);

            FileInputStream fis1 = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis1);
            laserShift = Integer.valueOf(prop.getProperty("laserShift"));
            mqttLocal = new MqttCom(BROKERLOCIP, CLIENTID);

            mqttLocal.setCallback(this, PATHACTZONE);
        } catch (IOException | InterruptedException | MqttException ex)
        {
            Logger.getLogger(Laserscanner.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * Diese Methode startet eine einmalige Messung.
     */
    public void singleScan()
    {
        try
        {
            tim.runSingleMeas();
            Thread.sleep(50);
        } catch (CommunicationNotRunningException ex)
        {
            System.out.println("Lasercommunication not running");
        } catch (LaserscannerStateException ex)
        {
            System.out.println("Laser in invalid state");
        } catch (IOException ex)
        {
            System.out.println("Can not reach laser. Exception: " + ex.getMessage());
        } catch (InterruptedException ex)
        {
            Logger.getLogger(Laserscanner.class.getName()).log(Level.SEVERE, null, ex);
        }

    }

    /**
     * Diese Methode startet eine andauernde Messung.
     */
    public void continiousScan()
    {
        try
        {
            tim.startContinuousMeas();
            Thread.sleep(50);
        } catch (CommunicationNotRunningException ex)
        {
            System.out.println("Lasercommunication not running");
        } catch (LaserscannerStateException ex)
        {
            System.out.println("Laser in invalid state");
        } catch (IOException ex)
        {
            System.out.println("Can not reach laser. Exception: " + ex.getMessage());
        } catch (InterruptedException ex)
        {
            Logger.getLogger(Laserscanner.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * Die Methode überprüft zuerst ob sich etwas im gesuchten Feld befindet.
     * Wenn dies der Fall ist filtert sie alle gemessenen Kanten nach Anzahl
     * Punkte, nach Toleranz in den Punkteverschiebungen und nach der tatsächlichen
     * Kantenlänge.
     *
     * @return status des Filters (noLine oder notDetected)
     */
    public String filter()
    {
        List<ExtractedLine> extractVectors1 = le1.extractLines(coordinates);      //Linien werden extrahiert
        List<ExtractedLine> extractVectors2 = le2.extractLines(coordinates);
        MinNumberReflectionsFilter mn1 = new MinNumberReflectionsFilter(3);       //Instanzierung des Filters nach minimaler Punkteanzahl mit Übergabe der Anzahl Punkte im Konstruktor
        MinNumberReflectionsFilter mn2 = new MinNumberReflectionsFilter(15);     
        List<ExtractedLine> filteredVectors1 = mn1.filter(extractVectors1);         //Filtert die Linien nach minimaler Punkteanzahl
        List<ExtractedLine> filteredVectors2 = mn2.filter(extractVectors2); 
        
        String status = null;
        boolean[] tmp1 = new boolean[filteredVectors2.size()];
        int cnt = 0;
        //Überprüfung ob irgend eine Linie gefunden wurde
        if (filteredVectors1.isEmpty())
        {
            status = "noLine";
        } else
        {
            boolean exist = false;
            // Überprüfung ob sich etwas im Feld befindet
            for (ExtractedLine line : filteredVectors1)
            {
                if (!exist && line.getEndReflection().getPoint().y > 0 && line.getStartReflection().getPoint().y > 0)
                {
                    if (!calcPoint(line))
                    {
                        exist = true;
                    }
                }
            }
            //Wenn etwas gefunden wurde, wird weiter gefiltert
            if (exist)
            {
                //Überprüfen ob bis jetzt relevante Linien gefunden wurden
                if (filteredVectors2.isEmpty())
                {
                    System.out.println("No Line detected!");
                    status = "notDetected";
                } else
                {
                    //Filtert die Linien nach Länge der zu erkennenden Maschine
                    for (ExtractedLine line : filteredVectors2)
                    {
                        int x, y;
                        double lenght = 0;
                        //Aufhebung der Laserverschiebung vom Mittelpunkt
                        line.getEndReflection().getPoint().y = line.getEndReflection().getPoint().y + laserShift;
                        line.getStartReflection().getPoint().y = line.getStartReflection().getPoint().y + laserShift;

                        //Berechnet die Länge der Linien mithilfe von Phytagoras
                        x = line.getEndReflection().getPoint().x - line.getStartReflection().getPoint().x;
                        y = line.getEndReflection().getPoint().y - line.getStartReflection().getPoint().y;
                        x = (int) Math.pow(x, 2);
                        y = (int) Math.pow(y, 2);
                        lenght = Math.sqrt(x + y);

                        /*Überschreiben aller Linien, die gelöscht werden müssen in ein
                         Array of boolean, weil die Einträge in einer Liste nach dem Löschen
                         sofort nachrutschen*/
                        if (lenght < 600 || lenght > 750)
                        {
                            tmp1[cnt] = true;
                        }
                        cnt++;

                    }
                    /*Löscht die zuvor gefilterten Linien aus der Liste mithilfe des 
                     Array of boolean.*/
                    int ii = 0;
                    int i = 0;
                    while (ii <= tmp1.length - 1)
                    {
                        if (tmp1[ii])
                        {
                            filteredVectors2.remove(i);
                            i--;
                        }
                        ii++;
                        i++;
                    }
                    /*Filtert die Linien mithilfe der calcPoint Methode und löscht sie
                     auf die selbe Art wie bei der Längenfilterung.
                     */
                    boolean[] tmp2 = new boolean[filteredVectors2.size()];
                    cnt = 0;
                    for (ExtractedLine line : filteredVectors2)
                    {
                        if (calcPoint(line))
                        {
                            tmp2[cnt] = true;
                        }
                        cnt++;
                    }

                    /*Löscht die zuvor gefilterten Linien aus der Liste mithilfe des 
                     Array of boolean.*/
                    ii = 0;
                    i = 0;
                    while (ii <= tmp2.length - 1)
                    {
                        if (tmp2[ii])
                        {
                            filteredVectors2.remove(i);
                            i--;
                        }
                        ii++;
                        i++;
                    }
                    //Überprüfung ob relevante Linien existieren
                    if (filteredVectors2.isEmpty())
                    {
                        System.out.println("No relevant Line detected!");
                        status = "notDetected";
                    } else
                    {
                        //Berechnung der übrigbleibenden Linie
                        calcPoint(filteredVectors2.get(0));
                        status = filteredVectors2.size() + " relevant Lines detected!";
                    }
                }
            } else
            {
                status = "noLine";
            }
        }
        System.out.println(status);
        return status;
    }

    /**
     * Die Methode berechnet den Mittelpunkt einer Kante und daraus dann einen
     * Punkt rechtwinklig vor der Kante, der um die Hälfte der Kante entfernt
     * ist. Überprüft ausserdem, ob sich der berechnete Punkt im richtigen Feld
     * befindet.
     *
     * @param line eine erkannte Linie
     * @return true, wenn der berechnete Punkt ausserhalb des richtigen Feldes
     * ist
     */
    public boolean calcPoint(ExtractedLine line)
    {
        int tmpx, tmpy, x, y, tmp;
        boolean outOfZone;
        System.out.println("Zielzone: " + actZone);
        //Berechnung des Mittelpunktes von der Maschine
        tmpx = (line.getEndReflection().getPoint().x - line.getStartReflection().getPoint().x) / 2;
        tmpy = (line.getEndReflection().getPoint().y - line.getStartReflection().getPoint().y) / 2;
        tmpx = line.getStartReflection().getPoint().x + tmpx;
        tmpy = line.getStartReflection().getPoint().y + tmpy;
        middlePoint.x = tmpx;
        middlePoint.y = tmpy;

        //Berechnung des Vektors von Mitte zu Rand
        x = tmpx - line.getEndReflection().getPoint().x;
        y = tmpy - line.getEndReflection().getPoint().y;
        /*Berechnung des Punktes vor der Maschine indem der halbe Maschinenvektor
         um 90 Grad gedreht wird.
         */
        tmp = -x;
        x = y;
        y = tmp;
        x = tmpx + x;
        y = tmpy + y;

        targetPoint.x = x;
        targetPoint.y = y;

        /*Rechnet den berechneten Mittelpunkt auf das absolute Koordinatenfeld um und
         überprüft mit dem zoneDetector ob der Punkt im richtigen Feld liegt.
         */
        Coord calcCoord = calcPointField(targetPoint, middlePoint, actual, true);
        System.out.println("Berechnete Zone: " + zo.zoneDetector(calcCoord));
        outOfZone = !actZone.equals(zo.zoneDetector(calcCoord));

        return outOfZone;
    }

    /**
     * Berechnet mithilfe zweier Punkte und der aktuellen Koordinate des
     * Robotinos, welche die Koordinaten vom Laser aus haben, einen Punkt auf
     * dem Spielfeld und den dazu gehörigen Winkel.
     *
     * @param targetPoint berechneter Zielpunkt
     * @param middlePoint berechneter Mittelpunkt der erkannten Linie
     * @param actualPos aktuelle Position des Robotinos
     * @param middle boolean, wenn mit dem Mittelpunkt gerechnet werden soll, ansonsten mit dem Zielpunkt
     * @return die berechnete Koordinate auf dem Spielfeld
     */
    public Coord calcPointField(Point targetPoint, Point middlePoint, Coord actualPos, boolean middle)
    {
        double actX, actY, actPhi, tX, tY, mX, mY, phi = 0, tmpT, tmpM;
        actX = actualPos.getX();
        actY = actualPos.getY();
        actPhi = actualPos.getPhi();

        /*Überschreiben der Werte auf das zum Laserkoordinatenfeld um 90 Grad
         verschobene Spielfeld*/
        tX = targetPoint.y;
        tY = -targetPoint.x;
        mX = middlePoint.y;
        mY = -middlePoint.x;
        actPhi = -actPhi;

        //Drehung (Rotation) der Koordinaten
        tmpT = tX;
        tX = tX * Math.cos(Math.toRadians(actPhi)) + tY * Math.sin(Math.toRadians(actPhi));
        tY = -tmpT * Math.sin(Math.toRadians(actPhi)) + tY * Math.cos(Math.toRadians(actPhi));

        tmpM = mX;
        mX = mX * Math.cos(Math.toRadians(actPhi)) + mY * Math.sin(Math.toRadians(actPhi));
        mY = -tmpM * Math.sin(Math.toRadians(actPhi)) + mY * Math.cos(Math.toRadians(actPhi));

        //Verschiebung (Translation) der Koordinaten
        tX = actX + (tX / 1000);
        tY = actY + (tY / 1000);

        mX = actX + (mX / 1000);
        mY = actY + (mY / 1000);

        //Berechnung des Winkels für jeden Viertel des Kreises
        if (mX > tX && mY > tY)
        {
            phi = Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
        }
        if (mX < tX && mY > tY)
        {
            phi = 180 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
        }
        if (mX < tX && mY < tY)
        {
            phi = 180 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
        }
        if (mX > tX && mY < tY)
        {
            phi = 360 + Math.toDegrees(Math.atan((mY - tY) / (mX - tX)));
        }
        //Überprüfen, ob middlePoint oder targetPoint zurückgegeben werden soll.
        if (middle)
        {
            return new Coord(mX, mY, phi);
        } else
        {
            return new Coord(tX, tY, phi);
        }
    }

    /**
     * Gettermethode für den Zielpunkt, welche noch die richtige Methode
     * ausführt, um den Punkt zu bekommen. Wenn der Filter keine Linie
     * durchlässt, schreibt die Methode den Punkt mit 0, 0. Wenn gar nichts im
     * Feld gefunden wird mit 1000, 1000.
     *
     * @return Berechneter Zielpunkt für den Robotino vom Laser aus
     */
    public Point getTargetPoint()
    {
        switch (filter())
        {
            case "notDetected":
                targetPoint.x = 0;
                targetPoint.y = 0;
                middlePoint.x = 0;
                middlePoint.y = 0;
                break;
            case "noLine":
                targetPoint.x = 1000;
                targetPoint.y = 1000;
                middlePoint.x = 1000;
                middlePoint.y = 1000;
                break;
        }
        return targetPoint;
    }

    /**
     * Gettermethode für den Mittelpunkt der Maschine. Um den Mittelpunkt zu
     * bekommen, muss zuerst die {@link #getTargetPoint() getTargetPoint()} 
     * Methode aufgerufen werden.
     *
     * @return Berechneter Mittelpunkt der Kante von der Maschine vom Laser aus
     */
    public Point getMiddlePoint()
    {
        return middlePoint;
    }

    /**
     * Implementierte Methode vom Interface ILaserscannerListener
     * 
     * @param data
     */
    @Override
    public void newMeasurementData(ILaserscannerMeasurementData data)
    {
        coordinates = new ArrayList<>();

        IScanData scanData = ScandataFactory.create(data);

        // filter data
        calculatedAverage = this.averageFilter.calculateAverage(scanData);
        try
        {
            calculatedAverage = this.thresholdValueFilter.filter(calculatedAverage);
        } catch (Exception ex)
        {
            
        }

        // calculate coordinates
        for (IScanReflectionData measurementData : calculatedAverage)
        {
            coordinates.add(CoordinatesCalculater.calculateCoordinates(measurementData));
        }

        //Array mit Distanzen
        distances = data.getAllDistanceValues();
    }

    /**
     * Implementierte Methode vom Interface ILaserscannerOperator
     * 
     * @param state
     */
    @Override
    public void newStateActice(State state)
    {
        System.out.println("New laser state active: " + state);
    }

    @Override
    public void errorOccured()
    {
        System.out.println("Laser ERROR");
    }

    /**
     * Gettermethode für das Array of ints.
     *
     * @return das Array of int mit 270 Werten in mm
     */
    public int[] getDistances()
    {
        return distances;

    }

    /**
     * Wird ausgeführt, wenn der Broker die Verbindung verloren hat.
     * 
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {

    }

    /**
     * Wird ausgeführt wenn eine Message auf einem subscribten Topic empfangen wird.
     * 
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        actZone = "Z" + message.toString();
    }

    /**
     * Wird ausgeführt wenn eine Message gesendet wurde.
     * 
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {

    }
}
