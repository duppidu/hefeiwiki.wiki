/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package environmentSensing;

import drive.Coord;
import static drive.Drive.actual;
import environmentSensing.gui.settings.DefaultSettingsManager;
import environmentSensing.laserScanner.ILaserscanner;
import environmentSensing.laserScanner.ILaserscannerListener;
import environmentSensing.laserScanner.ILaserscannerMeasurementData;
import environmentSensing.laserScanner.ILaserscannerOperator;
import environmentSensing.laserScanner.LaserscannerStateException;
import environmentSensing.laserScanner.tim55x.TiM55x;
import environmentSensing.laserScanner.tim55x.communication.CommunicationNotRunningException;
import environmentSensing.scandatahandling.IScanData;
import environmentSensing.scandatahandling.IScanReflectionData;
import environmentSensing.scandatahandling.coordinates.CoordinatesCalculater;
import environmentSensing.scandatahandling.coordinates.CoordinatesScandata;
import environmentSensing.scandatahandling.filters.AverageFilter;
import environmentSensing.scandatahandling.filters.MinNumberReflectionsFilter;
import environmentSensing.scandatahandling.filters.ThresholdValueFilter;
import environmentSensing.scandatahandling.lineExtraction.ExtractedLine;
import environmentSensing.scandatahandling.lineExtraction.LineExtracter;
import environmentSensing.scandatahandling.scandata.ScandataFactory;
import static fieldcommander.ExploControll.actParts;
import fieldcommander.ZoneCommander;
import java.awt.Point;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;

/**
 *
 * @author Michael Johner
 */
public class Laserscanner implements ILaserscannerListener, ILaserscannerOperator
{
    private static final Laserscanner INSTANCE = new Laserscanner();

    public static Laserscanner getINSTANCE()
    {
        return INSTANCE;
    }

    //CoordinatesScandata cs;
    private LineExtracter le = new LineExtracter(100);
    private ZoneCommander zc = new ZoneCommander();
    private AverageFilter averageFilter;
    private ThresholdValueFilter thresholdValueFilter;
    private DefaultSettingsManager defaultSettingsManager;
    private List<IScanReflectionData> calculatedAverage;
    private int[] distances;
    private int cntMachine = 0;
    private int laserShift;

    List<CoordinatesScandata> coordinates;

    private ILaserscanner tim;

    private List<ExtractedLine> vectors;
    private Point targetPoint, middlePoint;

    /**
     * Konstruktor. Verbindung zum Laser wird aufgebaut.
     */
    private Laserscanner()
    {
        targetPoint = new Point();
        middlePoint = new Point();
        try
        {

            this.defaultSettingsManager = new DefaultSettingsManager();
            this.averageFilter = new AverageFilter(this.defaultSettingsManager.getBufferSizeAverageFilter(), true);
            Properties prop = new Properties();

            tim = new TiM55x(this, this, "192.168.137.2", 2112);
            System.out.println("Laser found and connected");
            Thread.sleep(200);

            FileInputStream fis1 = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis1);
            laserShift = Integer.valueOf(prop.getProperty("laserShift"));
        } catch (IOException | InterruptedException ex)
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
     * nach Toleranz in den Punkteverschiebung und nach tatsächlichen
     * Kantenlänge.
     *
     * @return
     */
    public String filter()
    {
        System.out.println("Start filtering");
        String status = null;
        List<ExtractedLine> extractVectors = le.extractLines(coordinates);
        MinNumberReflectionsFilter mn = new MinNumberReflectionsFilter(15);
        extractVectors = mn.filter(extractVectors);
        this.vectors = extractVectors;
        boolean[] tmp1 = new boolean[vectors.size()];

        int cnt = 0;
        if (vectors.isEmpty())
        {
            System.out.println("No Line detected!");
            status = "noLine";
        } else
        {
            for (ExtractedLine line : vectors)
            {
                int x, y;
                double lenght = 0;
                //Aufhebung der Laserverschiebung vom Mittelpunkt
                line.getEndReflection().getPoint().y = line.getEndReflection().getPoint().y + laserShift;
                line.getStartReflection().getPoint().y = line.getStartReflection().getPoint().y + laserShift;

                x = line.getEndReflection().getPoint().x - line.getStartReflection().getPoint().x;
                y = line.getEndReflection().getPoint().y - line.getStartReflection().getPoint().y;
                x = (int) Math.pow(x, 2);
                y = (int) Math.pow(y, 2);

                lenght = Math.sqrt(x + y);
                System.out.println("Länge: " + lenght);

                /*Überschreiben aller Linien, die gelöscht werden müssen in ein
                 Array of boolean, weil die Einträge in einer Liste nach dem Löschen
                 sofort nachrutschen*/
                if (lenght < 600 || lenght > 750)
                {
                    tmp1[cnt] = true;
                }
                cnt++;

            }
            int ii = 0;
            int i = 0;
            while (ii <= tmp1.length - 1)
            {
                if (tmp1[ii])
                {
                    this.vectors.remove(i);
                    i--;
                }
                ii++;
                i++;

            }
            boolean[] tmp2 = new boolean[vectors.size()];
            cnt = 0;
            for (ExtractedLine line : vectors)
            {
                if (calcPoint(line))
                {
                    tmp2[cnt] = true;
                }
                cnt++;
            }
            cntMachine++;

            ii = 0;
            i = 0;
            while (ii <= tmp2.length - 1)
            {
                if (tmp2[ii])
                {
                    this.vectors.remove(i);
                    i--;
                }
                ii++;
                i++;

            }
            if (vectors.isEmpty())
            {
                System.out.println("No relevant Line detected!");
                status = "noLine";
                cntMachine = 0;
            } else
            {
                status = vectors.size() + " relevant Lines detected!";
            }
            System.out.println(status);
        }
        return status;

    }

    /**
     * Die Methode berechnet den Mittelpunkt einer Kante und daraus dann einen
     * Punkt rechtwinklig vor der Kante, der um die Hälfte der Kante entfernt
     * ist.
     */
    public boolean calcPoint(ExtractedLine line)
    {
        System.out.println("Calculating Point");
        int tmpx, tmpy, x, y, tmp;
        String actZone = null;
        String[] actZones = actParts;
        switch (Main.cfg.roboNr)
        {
            case 1:
                actZone = actZones[0 + cntMachine];
                break;
            case 2:
                actZone = actZones[2 + cntMachine];
                break;
            case 3:
                actZone = actZones[4 + cntMachine];
                break;
            default:
                System.out.println("Fail! I am no Robi like 1-3!");
                break;
        }
        actZone = "Z" + actZone;
        tmpx = (line.getEndReflection().getPoint().x - line.getStartReflection().getPoint().x) / 2;
        tmpy = (line.getEndReflection().getPoint().y - line.getStartReflection().getPoint().y) / 2;
        tmpx = line.getStartReflection().getPoint().x + tmpx;
        tmpy = line.getStartReflection().getPoint().y + tmpy;

        System.out.println("Zielzone: " + actZone);

        middlePoint.x = tmpx;
        middlePoint.y = tmpy;

        //Vektor von Mitte zu Rand
        x = tmpx - line.getEndReflection().getPoint().x;
        y = tmpy - line.getEndReflection().getPoint().y;

        tmp = -x;
        x = y;
        y = tmp;

        x = tmpx + x;
        y = tmpy + y;

        targetPoint.x = x;
        targetPoint.y = y;

        System.out.println("Point: " + x + " " + y);

        //Neu
        boolean outOfZone;
        if (actZone.equals(zc.zoneDedector(calcPointField(targetPoint, middlePoint, actual))))
        {
            outOfZone = false;
        } else
        {
            outOfZone = true;
        }

        return outOfZone;
    }

    public Coord calcPointField(Point targetPoint, Point middlePoint, Coord actualPos)
    {
        double actX, actY, actPhi, tX, tY, mX, mY, phi = 0, tmpT, tmpM;
        actX = actualPos.getX();
        actY = actualPos.getY();
        actPhi = actualPos.getPhi();

        tX = targetPoint.y;
        tY = -targetPoint.x;
        mX = middlePoint.y;
        mY = -middlePoint.x;
        actPhi = -actPhi;
        tmpT = tX;
        //Drehung (Rotation) der Koordinaten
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

    public Point getTargetPoint()
    {
        if (filter().equals("noLine"))
        {
            targetPoint.x = 0;
            targetPoint.y = 0;
            middlePoint.x = 0;
            middlePoint.y = 0;
        }
        vectors.removeAll(vectors);
        return targetPoint;
    }

    public Point getMiddlePoint()
    {
        return middlePoint;
    }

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

    public int[] getDistances()
    {
        return distances;

    }
}
