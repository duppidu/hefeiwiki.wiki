package drive;

import comm.MqttCom;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.MqttException;
import rec.robotino.api2.Odometry;

/**
 * Die Positioncontroller Klasse liest die aktuellen Koordinaten aus der
 * Odometrie und übergibt diese bei Änderungen an den Broker weiter.
 * Das Phi wird zudem von Rad in Grad umgewandelt.
 *
 * @author Bryan
 */
public class PositionController extends Odometry
{

    MqttCom mqtt;
    private Coord actual, lastcoords;
    private Speed speed;
    public static final double tolerance = 0.001;

    private String topicActual = "/robo/local/pos/actual";
    private String topicSpeed = "/robo/local/pos/speed";

    public PositionController()
    {
        speed = new Speed();
        actual = new Coord();
        lastcoords = new Coord();
        mqtt = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", "PositionController");
    }

    /**
     * Setzt die Korrdinaten des Robotinos.
     *
     * @author Bryan
     * @param coord
     * @see Coord
     */
    public void setPos(Coord coord)
    {
        set(coord.getX(), coord.getY(), (((coord.getPhi()) / 180) * Math.PI));
    }

    /**
     * Position des Robotinos wird aus den Drehgebern gelesen.
     * Die readingsEvent Methode wird aufgerufen sobald neue Odometriedaten
     * vorhanden sind und die processEvents Methode in der RobotCom aufgerufen
     * wird. Die Parameter die übergeben werden entsprechen den aktuellen
     * Koordinaten und den aktuellen Geschwindigkeiten des Robotinos. Damit der
     * Broker nicht überlastet wird werden die erhaltenen Daten erst gesendet
     * wenn die Differenz zwischen den letzten gesendeten und aktuellen Daten
     * grösser als tolerance.
     *
     * @author Bryan
     * @param x X Position in Meter
     * @param y Y Position in Meter
     * @param phi Winkel auf dem Feld
     * @param vx Geschwidigkeit in X Richtung
     * @param vy Geschwindigkeit in Y Richtung
     * @param omega Winkelgeschwindigkeit
     * @param sequence
     * @see Coord
     */
    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        if (phi > 0)
        {
            actual.setPos(x, y, ((phi / Math.PI) * 180));//Kann mit Math.toDegrees(phi) erstetzt werden.
        } else
        {
            actual.setPos(x, y, (360 + (phi / Math.PI ) * 180));//Kann mit 360+Math.toDegrees(phi) erstetzt werden.
        }
        speed.setSpeed(vx, vy, (float) ((omega / Math.PI) * 180));//Kann mit Math.toDegrees(omega) erstetzt werden.
        if (mqtt != null && (!actual.inRangeXY(lastcoords, tolerance) || !actual.inRangePhi(lastcoords, tolerance, 100)))
        {
            try
            {
                mqtt.send(topicActual, actual, 1, true);
                mqtt.send(topicSpeed, speed, 1, true);
                lastcoords.setPos(actual.getX(), actual.getY(), actual.getPhi());
            } catch (MqttException ex)
            {
                System.out.println(ex);
            }
        }
    }
}
