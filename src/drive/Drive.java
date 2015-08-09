package drive;

import cam.MarkerCoordinates;
import comm.MqttCom;
import laser.Laserscanner;
import java.awt.Point;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.*;
import rec.robotino.api2.*;

/**
 * Die Drive Klasse steuert "nur" die Bewegungen des Robotinos. Damit der
 * Robotino ohne zu Stocken auf dem Spielfeld fährt müssen die gewünschten
 * Methoden mindestens alle 100ms aufgerufen werden. Damit der Robotino genau
 * verfahren kann muss diese Zeit kleiner sein, dies bewirkt aber ein Anstieg
 * der CPU Belstung. Während den ersten Tests (POE 2015) wurde mit einer
 * Zykluszeit von 50-75ms gearbeitet. Die Drive Class wird nur von der
 * WayController Class benutzt.
 *
 * @author Bryan
 */
public class Drive implements MqttCallback
{

    public static Coord target; //Zielkoordinate
    public static Coord actual; //Aktuelle Koordinate wird durch Broker gesetzt
    public static Coord tmpCoord = new Coord();
    private Coord[] startCoords = new Coord[3];
    private Coord cornerTR;
    private Coord cornerTL;
    private Coord cornerBL;

    private Speed avoidSpeed; //Ausweichgeschwindigkeit wird durch Broker gesetzt

    private String goToTargetCase = "targetAlign"; //String für Switch Case im goToTarget
    private String exploreCase = "recMachine"; //String für Switch Case im explore
    private String approachCase = "start"; //String für Switch Case im approach
    private String topicActual = "/robo/local/pos/actual"; //Topic für aktuelle Position
    private String topicAvoidingSpeed = "/robo/local/pos/avoidingSpeed"; //Topic für Ausweichgeschwindigkeit.
    private String initState = "forward"; //String für Switch Case im initPos
    private String team = StartUp.cfg.teamColor;

    private double tolerance; //Toleranz für X und Y im Meter
    private double rotationTol; //Toleranz für Phi in Grad
    private double rotationFac; //Faktor für zweistufiges drehen
    private double breakDistance; //Distanz zum Abbremsen
    private double bandDistX; //Distanz der X Bande vom Nullpunkt
    private double bandDistY; //Distanz der Y Bande vom Nullpunkt
    private double distToMachine; //Distanz bis zur MPS
    private double infraredOffset; //Distanz des Infrarotsensors bis zum Rand des Robotinos.
    private double mpsSafetyDis; //Distanz die während des Rückwärtsfahren erreicht werden muss.
    private double pos1Offset; //
    private double pos2Offset;
    private double pos3Offset;
    private double pos4Offset;

    private float maxSpeed; //Maximale Geschwindigkeit
    public static float xSpeed; //Geschwindigkeit in X Richtung
    public static float ySpeed; // Geschwindigkeit in Y Richtung
    public static float omega; //Winkelgeschwindigkeit
    private float acceleration; //Beschleunigung für Rampe
    public static float aproachSpeed; //Anfahrgeschwindigkeit
    private float rotationSpeed; //Drehgeschwindigkeit

    private int laserTol; //Toleranz zum Ausrichten mit dem Laser in mm
    private int cntDone; //Zählt die Zyklen welche der Robotino gerade steht
    private int explore = 0; //Wird in Switch Case benötigt um zu entscheiden in welche Ecke der Robotino gehen muss.
    private int pixelTol; //Toleranz für das ausrichten mittels Kamera.
    private int cntInit = 0; //Zähler für die Zyklen, welche für den Durchschnitt der Laserwerte gebraucht werden
    private int cntCam = 0;
    private double tmpLaserY; //Temporärer Durchschnitt der Laserwerte in Y
    private double tmpLaserX; //Temporärer Durchschnitt der Laserwerte in X
    private int laserShift; //Verschiebung des Lasers von der Mitte des Robotinos
    private double cntZykl = 0; //Zähler um Anzahl der Zyklen zu zählen
    private double targetSearchTime; //Zeit aus File, definiert wie lange versucht wird auf Ziel zu fahren
    private final double anzZykl; // Speichert den die Anzahl Zyklen welche aus der Zielsuchzeit errechnet werden

    private MqttCom mqtt;
    private OmniDrive od;
    public PositionController pc;
    private Laserscanner ls;
    private DistanceSensor ds;
    private MarkerCoordinates mc;

    /**
     * Alle benötigten Klassen werden instanziert und initialisiert. Die
     * drive.xml Datei wird gelesen. MQTT Kommunikation wird aufgebaut.
     *
     * @author Bryan
     */
    public Drive()
    {
        actual = new Coord(0, 0, 0); //actual wird instanziert und auf 0,0,0 gesetzt.
        target = new Coord(0, 0, 0);//target wird instanziert und auf 0,0,0 gesetzt.
        od = new OmniDrive();
        pc = new PositionController();
        ls = Laserscanner.getINSTANCE();
        ls.continiousScan();//Laser fängt an zu messen.
        ds = new DistanceSensor();
        ds.setSensorNumber(0);//Der vordere Infrarotsensor wird ausgewählt.
        mc = new MarkerCoordinates();

        cornerTR = new Coord();
        cornerTL = new Coord();
        cornerBL = new Coord();
        startCoords = new Coord[3];
        startCoords[0] = new Coord(3.5, -0.28, 90);
        startCoords[1] = new Coord(3, -0.28, 90);
        startCoords[2] = new Coord(3.25, -0.83, 90);

        //Properties Datei wird eingelesen
        Properties prop = new Properties();
        try
        {
            FileInputStream fis1 = new FileInputStream("./config/drive.xml");
            prop.loadFromXML(fis1);
            tolerance = Double.valueOf(prop.getProperty("tolerance"));
            breakDistance = Double.valueOf(prop.getProperty("breakDistance"));
            maxSpeed = Float.valueOf(prop.getProperty("maxSpeed"));
            acceleration = Float.valueOf(prop.getProperty("acceleration"));
            aproachSpeed = Float.valueOf(prop.getProperty("aproachSpeed"));
            rotationTol = Float.valueOf(prop.getProperty("rotationTol"));
            rotationFac = Float.valueOf(prop.getProperty("rotationFac"));
            rotationSpeed = Float.valueOf(prop.getProperty("rotationSpeed"));
            bandDistX = Double.valueOf(prop.getProperty("bandDistX"));
            bandDistY = Double.valueOf(prop.getProperty("bandDistY"));
            laserTol = Integer.valueOf(prop.getProperty("laserTol"));
            distToMachine = Double.valueOf(prop.getProperty("distToMachine"));
            pixelTol = Integer.valueOf(prop.getProperty("pixelTol"));
            infraredOffset = Double.valueOf(prop.getProperty("infraredOffset"));
            mpsSafetyDis = Double.valueOf(prop.getProperty("mpsSafetyDis"));
            laserShift = Integer.valueOf(prop.getProperty("laserShift"));
            targetSearchTime = Double.valueOf(prop.getProperty("targetSearchTime"));
            pos1Offset = Double.valueOf(prop.getProperty("pos1Offset"));
            pos2Offset = Double.valueOf(prop.getProperty("pos2Offset"));
            pos3Offset = Double.valueOf(prop.getProperty("pos3Offset"));
            pos4Offset = Double.valueOf(prop.getProperty("pos4Offset"));
        } catch (IOException ex)
        {
            ex.printStackTrace();
            System.out.println("Fehler beim auslesen der Parameter aus dem Konfig File.");
        }

        //MQTT Kommunikation aufbauen und einschreiben
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "Drive");
        try
        {
            mqtt.setCallback(this, topicActual);
            mqtt.setCallback(this, topicAvoidingSpeed);
        } catch (MqttException ex)
        {
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }

        anzZykl = targetSearchTime / 0.075; // Berechnet Zeit zu Zyklen
    }

    /**
     * Ziel wird gesetzt. Übergabewert muss eine Coord Klasse sein.
     *
     * @param target Übergabewert muss eine Coord Klasse sein.
     * @see Coord
     * @author Bryan
     */
    public void setTarget(Coord target)
    {
        this.target = target;
        cornerTR.setPos(target.getX(), target.getY() + 1.2, 225);
        cornerTL.setPos(target.getX() - 1.7, target.getY() + 1.2, 315);
        /**
         * Temporär wegen Feldverkleinerung
         */
        if (cornerTR.getY() > 5)
        {
            cornerTR.setPos(target.getX(), target.getY() + 1.1, 225);
            cornerTL.setPos(target.getX() - 1.7, target.getY() + 1.1, 315);
        }
        /**
         * /Temporär
         */
        cornerBL.setPos(target.getX() - 1.7, target.getY(), 45);
        if (xSpeed > 0f) //Wenn während dem Fahren ein neues Ziel gesetzt wird.
        {
            xSpeed = aproachSpeed;
        }
        goToTargetCase = "targetAlign";
    }

    /**
     * Setzt die übergebene Coord Klasse als neues Ziel. Wird verwendet um
     * während der ExplorePhase in die Exken zu fahren.
     *
     * @author Bryan
     * @see Coord
     * @param corner
     */
    private void setCorner(Coord corner)
    {
        this.target = corner;
        goToTargetCase = "targetAlign";
    }

    /**
     * Robotino fährt solange Rückwärts bis der Infrarotsensor den gewünschten
     * Wert erreicht hat. ----------ERFAHRUNG ROBOCUP 2015 HEFEI---------- Für
     * Nächstes Jahr bitte die Hinteren zwei Infrarotsensoren beachten. Wenn
     * diese einen zu kleinen Wert haben Robotino Stoppen und warten bis der Weg
     * frei ist.
     *
     * @return True wenn Infrarotwert in der sich ni der Toleranz befindet.
     * @author Bryan
     */
    public boolean backwards()
    {
        boolean done = false;
        double dis = ds.distance();
        //Wert grösser als Soll => Robotino fährt vorwärts
        if (dis > mpsSafetyDis + infraredOffset)
        {
            xSpeed = 0f;
            done = true;
        } else//Wert kleiner als Soll => Robotino fährt rückwärts
        {
            xSpeed = -aproachSpeed;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    /**
     * Die align() berechnet die Differenz zwischen der aktuellen Position und
     * der Zielposotion. Die Differenz bestimmt danach die Drehrichtung und
     * Geschwindigkeit des Robotinos. Sobald der gewünschte Winkel erreicht ist
     * wird die Methode ein True zurückgeben.
     *
     * @author Bryan
     * @see Coord
     * @return True wenn Robotino ausgerichtet
     */
    private boolean align(Coord target)
    {
        boolean done;

        /**
         * Das erste IF überprüft ob sich der Robotino in der Gewünschten
         * Toleranz befindet. Dabei wurde die Toleranz noch durch einen Faktor
         * für das "grobe" Fahren multipliziert. Danach wird ermittelt in welche
         * Richtung sich der Robotino bewegen muss damit er einen möglichst
         * kleinen Weg hinterlegt. Die Geschwindigkeit wird mit 10 multipliziert
         * damit dieser Vorgang nicht zu lange dauert.
         */
        if (target.inRangePhi(actual, rotationTol, rotationFac) == false)
        {
            if ((target.sub(actual).getPhi() > 0 && target.sub(actual).getPhi() < 180) || target.sub(actual).getPhi() < -180)
            {
                omega = rotationSpeed * 10;
            } else
            {
                omega = -rotationSpeed * 10;
            }
            done = false;
        } else
        {
            /**
             * Überpüft ob sich der Robotino in der gewünschten Toleranz
             * befindet, wenn nicht dreht sich der Robotino in die entsprechende
             * Richtung um die Position zu erreichen.
             */
            if (target.inRangePhi(actual, rotationTol) == false)
            {
                if ((target.sub(actual).getPhi() > 0 && target.sub(actual).getPhi() < 180) || target.sub(actual).getPhi() < -180)
                {
                    omega = rotationSpeed;
                } else
                {
                    omega = -rotationSpeed;
                }
                done = false;
            } else//Wurde die Toleranz erreicht wird die Geschwindigkeit auf 0 gestzt.
            {
                omega = 0f;
                done = true;
            }
        }
        //Geschwindigkeiten werden an den Omnidrive weitergeleitet
        od.setVelocity(xSpeed, ySpeed, omega);

        return done;
    }

    /**
     * Die Beschleunigung wird bei jedem Aufruf zur aktuellen geschwindigkeit
     * dazu addiert. Wird maxSpeed erreicht wird ein true zurückgegeben.
     *
     * @author Bryan
     * @return True wenn Robotino maxSpeed erreicht hat
     */
    private boolean accelerate()
    {
        boolean done;
        if (xSpeed < maxSpeed)
        {
            xSpeed = xSpeed + acceleration;
            done = false;
        } else
        {
            done = true;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    /**
     * Der Robotino fährt solange gerade aus bis er die breakDistance erreicht
     * hat. Danach wird die Geschwindigkeit auf approachSpeed gesetzt.
     *
     * @author Bryan
     * @return True wennn sich der Robotino im breakDistance Feld befindet
     */
    private boolean travel()
    {
        boolean done;
        if (target.inRangeXY(actual, breakDistance))
        {
            done = true;
            xSpeed = aproachSpeed;
        } else
        {
            done = false;
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    /**
     * Der Robotino fährt so lange bis er sich in der Angegebenen Toleranz
     * befindet
     *
     * @return True wenn sich der Robotino in der gewünschten Toleranz befindet
     */
    private boolean decelerate()
    {
        boolean done;

        if (target.inRangeXY(actual, tolerance))
        {
            xSpeed = 0f;
            done = true;
        } else
        {
            done = false;
        }

        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    /**
     * Die approach Methode richtet den Robotino aus mittels Laseralign. Mittels
     * Tagerkennung wird die Position des Tags erkannt und der Robotin fährt vor
     * das Tag hin. Der Infrarotsensor misst die Distanz zwischen MPS und
     * Robotino. Der Übergabewert bestimmt die Position die der Robotino
     * anfährt. Wird 0 übergeben so fährt der Robotino direkt vor das Tag hin.
     * Wird eine Zahl von 1 bis 4 mitgegeben so fährt der Robotino zum
     * entsprechenden Positionsoffset.
     *
     * @author Bryan
     * @return True wenn sich der Robotino vor der MPS befindet.
     * @param position Int wert von 0 bis 4. Bestimmt welen Offset benutzt wird.
     */
    public boolean approach(int position)
    {
        boolean done = false;
        try
        {
            switch (approachCase)
            {
                case "align":
                    //Tagerkennung wird gestartet
                    mc.startCoordinateDetection();
                    approachCase = "center";
                    break;

                case "start":
                    //Der Robotino wird mittels Laser ausgerichtet
                    if (laserAlign(10))
                    {
                        approachCase = "align";
                    }
                    break;

                case "center":
                    //Der Robotino wird mittels Laser ausgerichtet
                    laserAlign(10);
                    //Der Robotino wird am Tag zentriert
                    double x = mc.coordinatesDetection();
                    if (x > 0)
                    {
                        if (x > 320 + pixelTol)
                        {
                            ySpeed = -aproachSpeed / 8;
                        } else if (x < 320 - pixelTol)
                        {
                            ySpeed = aproachSpeed / 8;
                        }
                        if (x < 320 + pixelTol && x > 320 - pixelTol)
                        {
                            cntCam++;
                        }
                    } else
                    {
                        od.setVelocity(-aproachSpeed, 0f, 0f);
                    }
                    if (x < 320 + pixelTol && x > 320 - pixelTol && cntCam > 5)
                    {
                        cntCam = 0;
                        ySpeed = 0f;
                        mc.terminateCoordinateDetection();
                        switch (position)
                        {
                            //Position wird berechnet und als Target gesetzt.
                            case 0:
                                approachCase = "approache";
                                break;
                            case 1:
                                if (actual.getPhi() < 90)
                                {
                                    setTarget(new Coord(actual.getX() + pos1Offset * Math.cos(Math.toRadians(270 + actual.getPhi())), actual.getY() + pos1Offset * Math.sin(Math.toRadians(270 + actual.getPhi())), 0));
                                } else
                                {
                                    setTarget(new Coord(actual.getX() + pos1Offset * Math.cos(Math.toRadians(actual.getPhi() - 90)), actual.getY() + pos1Offset * Math.sin(Math.toRadians(actual.getPhi() - 90)), 0));
                                }
                                approachCase = "sideways";
                                break;
                            case 2:
                                if (actual.getPhi() < 90)
                                {
                                    setTarget(new Coord(actual.getX() + pos2Offset * Math.cos(Math.toRadians(270 + actual.getPhi())), actual.getY() + pos2Offset * Math.sin(Math.toRadians(270 + actual.getPhi())), 0));
                                } else
                                {
                                    setTarget(new Coord(actual.getX() + pos2Offset * Math.cos(Math.toRadians(actual.getPhi() - 90)), actual.getY() + pos2Offset * Math.sin(Math.toRadians(actual.getPhi() - 90)), 0));
                                }
                                approachCase = "sideways";
                                break;
                            case 3:
                                if (actual.getPhi() < 90)
                                {
                                    setTarget(new Coord(actual.getX() + pos3Offset * Math.cos(Math.toRadians(270 + actual.getPhi())), actual.getY() + pos3Offset * Math.sin(Math.toRadians(270 + actual.getPhi())), 0));
                                } else
                                {
                                    setTarget(new Coord(actual.getX() + pos3Offset * Math.cos(Math.toRadians(actual.getPhi() - 90)), actual.getY() + pos3Offset * Math.sin(Math.toRadians(actual.getPhi() - 90)), 0));
                                }
                                approachCase = "sideways";
                                break;
                            case 4:
                                if (actual.getPhi() < 90)
                                {
                                    setTarget(new Coord(actual.getX() + pos4Offset * Math.cos(Math.toRadians(270 + actual.getPhi())), actual.getY() + pos4Offset * Math.sin(Math.toRadians(270 + actual.getPhi())), 0));
                                } else
                                {
                                    setTarget(new Coord(actual.getX() + pos4Offset * Math.cos(Math.toRadians(actual.getPhi() - 90)), actual.getY() + pos4Offset * Math.sin(Math.toRadians(actual.getPhi() - 90)), 0));
                                }
                                approachCase = "sideways";
                                break;
                            default:
                                break;
                        }
                    }
                    break;

                case "sideways":
                    //Solange die Position nicht erreicht ist fährt der Robotino nach rechts.
                    if (target.inRangeXY(actual, tolerance))
                    {
                        ySpeed = 0f;
                        approachCase = "approache";
                    } else
                    {
                        ySpeed = aproachSpeed;
                    }
                    od.setVelocity(0f, ySpeed, 0f);
                    break;

                case "approache":
                    //Der Robotino wird mittels Laser ausgerichtet
                    laserAlign(10);

                    //Der Robotino fährt zur MPS hin
                    double dis = ds.distance();
                    if (dis > distToMachine + infraredOffset)
                    {
                        xSpeed = aproachSpeed;
                    } else
                    {
                        xSpeed = -aproachSpeed;
                    }
                    if (dis < distToMachine + infraredOffset + tolerance / 2 && dis > distToMachine + infraredOffset - tolerance / 2)
                    {
                        xSpeed = 0f;
                        approachCase = "stop";
                    }
                    break;

                case "stop":
                    //Tagerkennung wird gestoppt
//                    mc.terminateCoordinateDetection();
                    done = true;
                    approachCase = "start";
                    break;

                default:
                    approachCase = "start";
                    break;
            }
        } catch (IOException ex)
        {
            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
        }
        od.setVelocity(xSpeed, ySpeed, omega);
        return done;
    }

    /**
     * Diese Methode steuert die korrekte abfolge um ein Ziel erreichen zu
     * können. Abfolge: Align, Accelerate, Travel, Decelerate, Align
     *
     * @author Bryan
     * @return True wenn sich der Robotino auf dem Ziel befindet
     */
    public boolean goToTarget()
    {
        boolean done = false;
        tmpCoord.setPos(0, 0, target.calcAngle(actual));

        switch (goToTargetCase)
        {
            case "targetAlign":
                //Zielorientierung
                if (align(tmpCoord))
                {
                    goToTargetCase = "accelerate";
                }
                cntZykl = 0;
                break;

            case "accelerate":
                align(tmpCoord);
                //Beschleunigung
                if (accelerate())
                {
                    goToTargetCase = "travel";
                }
                break;

            case "travel":
                align(tmpCoord);
                //Reisen bis Breakdistance erreicht
                if (travel())
                {
                    goToTargetCase = "decelerate";
                }
                break;

            case "decelerate":
                align(tmpCoord);
                //Bremsen
                if (decelerate())
                {
                    goToTargetCase = "machineAlign";
                }
                break;

            case "machineAlign":
                //An target ausrichten
                ySpeed = 0f; //Damit der Robotino nach dem erreichen des Zieles nicht mehr ausweicht. Dieses Problem hatten wir sehr selten aber diese Zeile sollte das Problem beheben.
                done = align(target);
                break;

            default:
                done = false;
                break;
        }

        if (target.inRangeXY(actual, 1) && (goToTargetCase.equals("travel") || goToTargetCase.equals("decelerate")))
        {
            cntZykl++;
            if (cntZykl >= anzZykl)
            {
                xSpeed = 0f;
                ySpeed = 0f;
                cntZykl = 0;
                goToTargetCase = "machineAlign";
            }
        } else
        {
            cntZykl = 0;
        }
        return done;
    }

    /**
     * Die Methode laserAlign lässt den Robotino so lange in die richtige
     * Richtung drehen, bis zwei festgelegt Punkte die selbe Entfernung
     * aufweisen. Das heisst der Robotino steht gerade im rechten Winkel vor
     * einer Wand.
     *
     * @author michael johner
     * @param tolerance Toleranz zwischen beiden Punkten in mm
     * @return true, wenn der Robotino eine bestimmte Anzahl Zyklen gerade steht
     */
    private boolean laserAlign(int tolerance)
    {
        boolean done = false;
        int startRange = 119;           //Rechter Wert
        int endRange = 149;             //Linker Wert
        int[] laservalues = ls.getDistances();

        if (laservalues[startRange] > laservalues[endRange] + tolerance) //Bedingung für Linksdrehung
        {
            omega = rotationSpeed / 2;
            cntDone = 0;
        }
        if (laservalues[startRange] < laservalues[endRange] - tolerance) //Bedingung für Rechtsdrehung
        {
            omega = -rotationSpeed / 2;
            cntDone = 0;
        }
        if (laservalues[startRange] <= laservalues[endRange] + tolerance && laservalues[startRange] >= laservalues[endRange] - tolerance) //Setzen der done Variable
        {
            omega = 0f;
            cntDone++;
        }
        if (cntDone == 6)
        {
            done = true;
        }
        //setzen der Drehgeschwindigkeit
        od.setVelocity(0, 0, omega);
        return done;
    }

    /**
     * *************************alt*********************************************
     * Die Methode wird aufgerufen, um die genaue Position am Anfang der
     * Setupphase zu bestimmen und zu setzen. Dazu muss der Robotino ungefähr
     * gerade in die Entryzone, Blick richtung Nullpunkt des Feldes, gesetzt
     * werden. (Diese Methode kann eventuell ausgebaut werden, sodass die
     * Robotinos am Anfang der Explorationsphase nicht im Feld stehen.)
     * *************************************************************************
     *
     * ************************neu**********************************************
     * Die Methode setzt feste am Boden markierte Punkte als aktueller Standort.
     * Je nach Teamfarbe werden die Punkte automatisch angepasst.
     * *************************************************************************
     * Siehe auch Änderungen in anderen Klassen: 
     * {@link stateMachine.StateMachine#handleSetup() StateMachine.handleSetup()}
     * 
     * @author michael johner
     * @param laserDist Array of Int mit 270 Laserwerten
     * @return true, wenn die Position gesetzt wurde
     */
    public boolean initPos(/*int[] laserDist*/)
    {
        boolean done = false;/*
         int[] array = ls.getDistances();
         //Ablauf zum setzen der Position
         switch (initState)
         {
         //Vorwärtsfahren bis Wert erreicht
         case "forward":
         if (array[134] > 440)
         {
         od.setVelocity(aproachSpeed * 4, 0, 0);
         } else
         {
         initState = "align";
         }
         break;
         //Ausrichten mithilfe der LaserAlign Methode
         case "align":
         if (array[134] > 440)
         {
         initState = "forward";
         }
         if (laserAlign(laserTol))
         {
         cntInit = 0;
         initState = "measure";
         }
         break;
         //Messen der Durchschnittswerte des Lasers
         case "measure":
         tmpLaserY = (array[134] + tmpLaserY) / 2;
         switch (StartUp.cfg.teamColor)
         {
         case "Cyan":
         tmpLaserX = (array[224] + tmpLaserX) / 2;
         break;
         case "Magenta":
         tmpLaserX = (array[44] + tmpLaserX) / 2;
         break;
         default:
         System.out.println("Invalid Teamcolor!!!");
         break;
         }
         cntInit++;
         if (cntInit == 10)
         {
         initState = "write";
         cntInit = 0;
         }
         break;
         //Schreiben der Durchschnittswerte als neue Position
         case "write":
         switch (StartUp.cfg.teamColor)
         {
         case "Cyan":
         double x = ((tmpLaserY + laserShift) / 1000) + bandDistX;
         double y = (tmpLaserX / 1000) + bandDistY;
         System.out.println("Position set: " + x + " " + y + " 180");
         pc.setPos(new Coord(x, y, 180));     //Setzen der aktuell errechneten Werte.
         done = true;
         //System.out.println("Position setted with X="+(bandDistX + ((tmpLaserY + laserShift) / 1000))+" Y="+ (bandDistY + (tmpLaserX / 1000))+" Phi=180");
         break;
         case "Magenta":
         double xx = -((tmpLaserY + laserShift) / 1000) - bandDistX;
         double yy = (tmpLaserX / 1000) + bandDistY;
         System.out.println("Position set: " + xx + " " + yy + " 0");
         pc.setPos(new Coord(xx, yy, 0));     //Setzen der aktuell errechneten Werte.
         done = true;
         //System.out.println("Position setted with X="+(-bandDistX - ((tmpLaserY - laserShift) / 1000))+" Y="+ (bandDistY + (tmpLaserX / 1000))+" Phi=0");
         break;
         default:
         System.out.println("Invalid Teamcolor!!!");
         break;
         }
         break;
         default:
         initState = "forward";
         break;
         }*/

        if (team.equals("Magenta"))
        {
            startCoords[StartUp.cfg.roboNr - 1].setX(-startCoords[StartUp.cfg.roboNr - 1].getX());
        }
        pc.setPos(startCoords[StartUp.cfg.roboNr - 1]);
        done = true;
        return done;
    }

    /**
     * Diese Methode dient dazu, einen Punkt vor einer erkannten Maschine auf
     * einen Punkt auf dem absoluten Koordinatenfeld zu berechnen.
     *
     * @author michael johner
     * @return String "notDetected", wenn keine Maschine gefunden wurde, String
     * "detected", wenn eine Maschine gefunden wurde, String "noLine", wenn sich
     * nichts im Feld befindet.
     */
    private String recognizeMachine()
    {
        String done = null;
        Point targetPoint;
        Point middlePoint;
        targetPoint = ls.getTargetPoint();
        middlePoint = ls.getMiddlePoint();
        //Überprüfen auf Sonderfälle
        if (targetPoint.x == 0 && targetPoint.y == 0)
        {
            done = "notDetected";
        } else if (targetPoint.x == 1000 && targetPoint.y == 1000)
        {
            done = "noLine";
        } else
        {
            // Neues Ziel setzen mit dem berechneten Punkt
            setTarget(ls.calcPointField(targetPoint, middlePoint, actual, false));
            done = "detected";
        }
        return done;
    }

    /**
     * In der Explore Methode wird mittels Laser Kantenerkennung eine MPS
     * gesucht. Wird eine gefunden so wird sie angefahren. Wird jedoch keine
     * gefunden so fährt der Robotino an eine andere Position und beginnt von
     * vorne. Nach mindestens 3 Punkten sollte der Laser eine Kante gefunden
     * haben. Findet die Kantenerkenntung beim vierten Punkt keine Kante so wird
     * ein next auf den Broker gesendet. Ergibt die Kantenerkennung ein noLine
     * wird ebenfalls ein next gesendet.
     *
     * @author Bryan
     * @return True wenn der Robotino vor der MPS steht.
     */
    public boolean explore()
    {
        boolean done = false;
        switch (exploreCase)
        {
            case "recMachine":
                String tmp = recognizeMachine();
                if (tmp.equals("detected"))
                {
                    exploreCase = "goToMPS";
                } else if (tmp.equals("notDetected"))
                {
                    exploreCase = "setTarget";
                } else if (tmp.equals("noLine"))
                {
                    try
                    {
                        mqtt.sendString("/robo/local/pos/inpos", "next");
                        Thread.sleep(1000);
                    } catch (MqttException | InterruptedException ex)
                    {
                        Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
                    }
                    explore = 0;
                }

                break;

            case "goToMPS":
                if (goToTarget())
                {
                    exploreCase = "back";
                }
                break;

            case "back":
                if (backwards())
                {
                    explore = 0;
                    done = true;
                    exploreCase = "recMachine";
                }
                break;

            case "setTarget":
                switch (explore)
                {
                    //Setzt das Ziel in die Ecken des Feldes
                    case 0:
                        setCorner(cornerTR);
                        explore++;
                        exploreCase = "goToCorner";
                        break;
                    case 1:
                        setCorner(cornerTL);
                        explore++;
                        exploreCase = "goToCorner";
                        break;
                    case 2:
                        setCorner(cornerBL);
                        explore++;
                        exploreCase = "goToCorner";
                        break;
                    case 3:
                        try
                        {
                            mqtt.sendString("/robo/local/pos/inpos", "next");
                        } catch (MqttException ex)
                        {
                            Logger.getLogger(Drive.class.getName()).log(Level.SEVERE, null, ex);
                        }
                        explore = 0;
                        exploreCase = "recMachine";
                        break;
                    default:
                        break;

                }
                break;

            case "goToCorner":
                if (goToTarget())
                {
                    exploreCase = "recMachine";
                }
                break;

            default:
                exploreCase = "recMachine";
                done = false;
                break;
        }

        return done;
    }

    /**
     * Stoppt der Robotino im Falle eines Crashes oder Pausen Status der Refbox.
     * Als Crasherkennung wird der Bumper benötigt.
     *
     * @author Bryan
     */
    public void stop()
    {
        if (!goToTargetCase.equals("machineAlign"))
        {
            goToTargetCase = "targetAlign";
        }
        xSpeed = 0f;
        ySpeed = 0f;
        omega = 0f;
        od.setVelocity(xSpeed, ySpeed, omega);
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        throw new UnsupportedOperationException("Drive Class lost the connetion to the local Broker.");
    }

    /**
     * MessageArrived wird aufgerufen sobald eine Meldung auf dem Broker
     * angekommen ist. Die Topics werden mittels topic.equals überprüft und auf
     * die entsprechenden Objekte geschrieben. Wird beim topicAvoidingSpeed ein
     * 10f übermittelt so werden die Geschwindigkeiten auf die default Werte
     * zurückgesetzt.
     * 
     * @see Coord
     * @see Speed
     * @author Bryan
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        if (topic.equals(topicActual))
        {
            ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                actual = (Coord) d;
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
            }
        }
        if (topic.equals(topicAvoidingSpeed))
        {
            ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());
            try
            {
                ObjectInputStream o = new ObjectInputStream(b);
                Serializable d = (Serializable) o.readObject();
                avoidSpeed = (Speed) d;
                if (goToTargetCase != "machineAlign" && goToTargetCase != "targetAlign")
                {
                    if (avoidSpeed.getVx() != 10f)
                    {
                        xSpeed = avoidSpeed.getVx();
                    } else
                    {
                        switch (goToTargetCase)
                        {
                            case "accelerate":
                                xSpeed = maxSpeed;
                                break;
                            case "travel":
                                xSpeed = maxSpeed;
                                break;
                            case "decelerate":
                                xSpeed = aproachSpeed;
                                break;
                            default:
                                break;
                        }
                    }
                    ySpeed = avoidSpeed.getVy();
                } else
                {
                    xSpeed = 0f;
                }
            } catch (IOException | ClassNotFoundException ex)
            {
                System.out.println(ex);
            }
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
    }

}
