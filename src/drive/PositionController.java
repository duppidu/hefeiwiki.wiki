/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import main.Main;
import org.eclipse.paho.client.mqttv3.MqttException;
import rec.robotino.api2.Odometry;

/**
 * Die PositionController Class berechnet die Theoretische Position des
 * Robotinos anhand der Drehgeber die in den Motoren integriert sind. Die Class
 * verfügt über mehrere Setter und Getter. Die Koordinaten können zusammen oder
 * separat eingegeben werden. Die Koordinaten oder Geschwindigkeiten werden
 * jedoch separat ausgelesen.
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
        mqtt = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", "PositionController");
    }

    public void setPos(Coord coord)
    {
        set(coord.getX(), coord.getY(), (((coord.getPhi()) / 180) * Math.PI));
    }

    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        if (phi > 0)
        {
            actual.setPos(x, y, ((phi / Math.PI) * 180));
        } else
        {
            actual.setPos(x, y, (360 + (phi / Math.PI) * 180));
        }
        speed.setSpeed(vx, vy, (float) ((omega / Math.PI) * 180));
        if (mqtt != null && (!actual.inRangeXY(lastcoords, tolerance) || !actual.inRangePhi(lastcoords, tolerance,100)))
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
