/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package environmentSensing;

import drive.Coord;
import static drive.Drive.actual;
import static drive.Drive.target;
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
import fieldcommander.ZoneCommander;
import java.awt.Point;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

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

    CoordinatesScandata cs;
    LineExtracter le = new LineExtracter(100);
    ZoneCommander zc = new ZoneCommander();
    private AverageFilter averageFilter;
    private ThresholdValueFilter thresholdValueFilter;

    private LineExtracter lineExtracter;
    private MinNumberReflectionsFilter minNumberReflectionsFilter;
    private DefaultSettingsManager defaultSettingsManager;
    private ILaserscannerMeasurementData data;
    List<IScanReflectionData> calculatedAverage;
    private int[] distances;

    List<CoordinatesScandata> coordinates;

    private ILaserscanner tim;

    private List<ExtractedLine> vectors;
    private Point targetPoint, middlePoint;

    /**
     * Konstruktor. Verbindung zum Laser wird aufgebaut.
     */
    public Laserscanner()
    {
        targetPoint = new Point();
        middlePoint = new Point();
        try
        {

            this.defaultSettingsManager = new DefaultSettingsManager();
            this.averageFilter = new AverageFilter(this.defaultSettingsManager.getBufferSizeAverageFilter(), true);

            tim = new TiM55x(this, this, "192.168.137.2", 2112);
            System.out.println("Laser found and connected");

        } catch (IOException ex)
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
    public String filter(Coord targetZone)
    {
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
                line.getEndReflection().getPoint().y = line.getEndReflection().getPoint().y + 103;
                line.getStartReflection().getPoint().y = line.getStartReflection().getPoint().y + 103;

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
                if (calcpoint(line, targetZone))
                {
                    tmp2[cnt] = true;
                }
                cnt++;
            }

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
    public boolean calcpoint(ExtractedLine line, Coord targetZone)
    {
        int tmpx, tmpy, x, y, tmp;
        String hallo = zc.zoneDedector(actual);
        tmpx = (line.getEndReflection().getPoint().x - line.getStartReflection().getPoint().x) / 2;
        tmpy = (line.getEndReflection().getPoint().y - line.getStartReflection().getPoint().y) / 2;
        tmpx = line.getStartReflection().getPoint().x + tmpx;
        tmpy = line.getStartReflection().getPoint().y + tmpy;

        System.out.println("middle: " + tmpx + " " + tmpy);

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
        boolean outOfZone = false;
        double actX, actY, actPhi, tX, tY, mX, mY, phi = 0, tmpT, tmpM;

        actX = actual.getX();
        actY = actual.getY();
        actPhi = actual.getPhi();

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

        System.out.println("TargetZone: X" + targetZone.getX() + " Y" + targetZone.getY());

        if (targetZone.getPhi() < 135 + 5 && targetZone.getPhi() > 135 - 5)
        {
            System.out.println("135");
            if ((mX < targetZone.getX() - 2 || mX > targetZone.getX()) || (mY < targetZone.getY() || mY > targetZone.getY() + 1.5))
            {
                outOfZone = true;
            } else
            {
                outOfZone = false;
            }
        }
        if (targetZone.getPhi() < 225 + 5 && targetZone.getPhi() > 225 - 5)
        {
            System.out.println("225");
            if ((mX < targetZone.getX() - 2 || mX > targetZone.getX()) || (mY < targetZone.getY() - 1.5 || mY > targetZone.getY()))
            {
                outOfZone = true;
            } else
            {
                outOfZone = false;
            }
        }
        if (targetZone.getPhi() < 45 + 5 && targetZone.getPhi() > 45 - 5)
        {
            System.out.println("45");
            if ((mX < targetZone.getX() || mX > targetZone.getX() + 2) || (mY < targetZone.getY() || mY > targetZone.getY() + 1.5))
            {
                outOfZone = true;
            } else
            {
                outOfZone = false;
            }
        }
        if (targetZone.getPhi() < 315 + 5 && targetZone.getPhi() > 315 - 5)
        {
            System.out.println("315");
            if ((mX < targetZone.getX() || mX > targetZone.getX() + 2) || (mY < targetZone.getY() - 1.5 || mY > targetZone.getY()))
            {
                outOfZone = true;
            } else
            {
                outOfZone = false;
            }
        }

        return outOfZone;
    }

    public Point getTargetPoint(Coord targetZone)
    {
        if (filter(targetZone).equals("noLine"))
        {
            targetPoint.x = 0;
            targetPoint.y = 0;
            middlePoint.x = 0;
            middlePoint.y = 0;
        }
        System.out.println(vectors.size());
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
        //this.coordinates = coordinates;

        //Array mit Distanzen
        this.data = data;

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
