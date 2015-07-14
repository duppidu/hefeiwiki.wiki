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
     * @return
     */
    public static Laserscanner getINSTANCE()
    {
        return INSTANCE;
    }

    //CoordinatesScandata cs;
    private LineExtracter le1 = new LineExtracter(80); //Instanzierung des Lineextracters mit Übergabe der Toleranz im Konstruktor
    private LineExtracter le2 = new LineExtracter(100);
    private MqttCom mqttLocal;
    private Zones zo = new Zones();
    private AverageFilter averageFilter;
    private ThresholdValueFilter thresholdValueFilter;
    private List<IScanReflectionData> calculatedAverage;
    private ILaserscanner tim;
    private List<CoordinatesScandata> coordinates;

    private Point targetPoint, middlePoint;
    private int[] distances;
    private int cntMachine = 0;         //Zähler für die Unterscheidung der Maschinen in der Explorationsphase
    private int laserShift;             //Verschiebung des Lasers vom Mittelpunkt des Robotinos
    private int cntNoLine = 0;
    private final int measureCorners = 4;
    private String laserIp, actZone;
    private final String PATHACTZONE = "/robo/local/explo/newjob";
    private final String BROKERLOCIP = "tcp://" + StartUp.cfg.robotIp + ":1883";
    private final String CLIENTID = "Laserscanner";

    /**
     * Konstruktor. Verbindung zum Laser wird aufgebaut und die Verschiebung des
     * Lasers aus dem File ausgelesen.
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
     * In dieser Methode wird eine einmalige Messung ausgeführt.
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
     * In dieser Methode wird eine dauernde Messung gestartet.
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
     * Die Methode filter filtert alle gemessenen Kanten nach Anzahl Punkte,
     * nach Toleranz in den Punkteverschiebungen und nach tatsächlichen
     * Kantenlänge.
     *
     * @return noLine wenn keine Linie durch den Filter findet
     */
    public String filter()
    {
        List<ExtractedLine> extractVectors1 = le1.extractLines(coordinates);      //Linien werden extrahiert
        List<ExtractedLine> extractVectors2 = le2.extractLines(coordinates);
        MinNumberReflectionsFilter mn1 = new MinNumberReflectionsFilter(3);
        MinNumberReflectionsFilter mn2 = new MinNumberReflectionsFilter(15);     //Instanzierung des Filters nach minimaler Punkteanzahl mit Übergabe der Anzahl Punkte im Konstruktor
        List<ExtractedLine> filteredVectors1 = mn1.filter(extractVectors1);
        List<ExtractedLine> filteredVectors2 = mn2.filter(extractVectors2); //Filtert die Linien nach minimaler Punkteanzahl
        String status = null;
        boolean[] tmp1 = new boolean[filteredVectors2.size()];
        int cnt = 0;
        if (filteredVectors1.isEmpty())
        {
            status = "noLine";
            cntMachine++;
            cntNoLine = 0;
            System.out.println("halal");
        } else
        {
            boolean exist = false;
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
            if (exist)
            {
                System.out.println("koscher");
                //Überprüfen ob bis jetzt relevante Linien gefunden wurden
                if (filteredVectors2.isEmpty())
                {
                    System.out.println("drägedi");
                    System.out.println("No Line detected!");
                    status = "notDetected";
                    cntNoLine++;
                    if (cntNoLine >= measureCorners)
                    {
                        cntNoLine = 0;
                        cntMachine++;
                    }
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
                        x = line.getEndReflection(). getPoint().x - line.getStartReflection().getPoint().x;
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
                        System.out.println("dürüm");
                        System.out.println("No relevant Line detected!");
                        status = "notDetected";
                        cntNoLine++;
                        if (cntNoLine >= measureCorners)
                        {
                            cntNoLine = 0;
                            cntMachine++;
                        }
                    } else
                    {
                        calcPoint(filteredVectors2.get(0));
                        status = filteredVectors2.size() + " relevant Lines detected!";
                        cntMachine++;
                    }
                }
            } else
            {
                status = "noLine";
                cntMachine++;
                cntNoLine = 0;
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
     * @param line
     * @return true, wenn der berechnete Punkt ausserhalb des richtigen Feldes
     * ist
     */
    public boolean calcPoint(ExtractedLine line)
    {
        int tmpx, tmpy, x, y, tmp;
        boolean outOfZone;
        /*String actZone = null;
        String[] actZones = actParts;
        
        //Übernimmt je nach Robotinonummer ein anderes Feld
        switch (StartUp.cfg.roboNr)
        {
            case 1:
                actZone = actZones[0 + cntMachine];
                break;
            case 2:
                actZone = actZones[4 + cntMachine];
                break;
            case 3:
                actZone = actZones[8 + cntMachine];
                break;
            default:
                System.out.println("Fail! I am no Robi like 1-3!");
                break;
        }
        actZone = "Z" + actZone;*/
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

        /*Rechnet den berechneten Punkt auf das absolute Koordinatenfeld um und
         überprüft mit dem zoneDetector ob der Punkt im richtigen Feld liegt.
         */
        Coord test=calcPointField(targetPoint, middlePoint, actual);
        System.out.println("Berechnete Zone: "+zo.zoneDetector(test));
        if (actZone.equals(zo.zoneDetector(test)))
        {
            outOfZone = false;
        } else
        {
            outOfZone = true;
        }

        return outOfZone;
    }

    /**
     * Berechnet mithilfe zweier Punkte und der aktuellen Koordinate des
     * Robotinos, welche die Koordinaten vom Laser aus haben, einen Punkt auf
     * dem Spielfeld und den dazu gehörigen Winkel.
     *
     * @param targetPoint
     * @param middlePoint
     * @param actualPos
     * @return die berechnete Koordinate auf dem Spielfeld
     */
    public Coord calcPointField(Point targetPoint, Point middlePoint, Coord actualPos)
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
        return new Coord(tX, tY, phi);

    }

    /**
     * Gettermethode für den Zielpunkt, welche noch die richtige Methode
     * ausführt, um den Punkt zu bekommen. Wenn der Filter keine Linie
     * durchlässt, schreibt die Methode den Punkt mit 0, 0.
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
     * bekommen, muss zuerst die getTargetPoint() Methode aufgerufen werden.
     *
     * @return Berechneter Mittelpunkt der Kante von der Maschine vom Laser aus
     */
    public Point getMiddlePoint()
    {
        return middlePoint;
    }

    /**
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
            //Logger.getLogger(LaserscannerFascade.class.getName()).log(Level.SEVERE, null, ex);// Auskommentiert weil nervt.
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

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        actZone="Z"+message.toString();
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        
    }
}
