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
    private Coord actualPos, lastcoords, difference;
    private Speed speed;
    public static final double tolerance = 0.001;

    public PositionController()
    {
        speed = new Speed();
        actualPos = new Coord();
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
            actualPos.setPos(x, y, ((phi / Math.PI) * 180));
        } else
        {
            actualPos.setPos(x, y, (360 + (phi / Math.PI) * 180));
        }
        speed.setSpeed(vx, vy, (float) ((omega / Math.PI) * 180));
        difference = actualPos.sub(lastcoords);
        if (mqtt != null && (difference.getX() > tolerance || difference.getX() < -tolerance || difference.getY() > tolerance || difference.getY() < -tolerance || difference.getPhi() > tolerance || difference.getPhi() < -tolerance))
        {
            try
            {
                mqtt.send("robo/local/pos/actual", actualPos, 1, true);
                mqtt.send("robo/local/pos/speed", speed, 1, true);
                lastcoords.setPos(actualPos.getX(), actualPos.getY(), actualPos.getPhi());
            } catch (MqttException ex)
            {
                System.out.println(ex);
            }
        }
    }
}
