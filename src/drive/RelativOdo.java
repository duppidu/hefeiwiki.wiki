/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import comm.MqttCom;
import rec.robotino.api2.Odometry;

/**
 * Die RelativOdo Class berechnet die Theoretische Position des Robotinos
 * anhand der Drehgeber die in den Motoren integriert sind. Die Class verfügt
 * über mehrere Setter und Getter. Die Koordinaten können zusammen oder separat
 * eingegeben werden. Die Koordinaten oder Geschwindigkeiten werden jedoch
 * separat ausgelesen.
 *
 * @author Bryan
 */
public class RelativOdo extends Odometry
{
    private Coord coord;

    public void setPos(Coord coords)
    {
        set(coords.getX(), coords.getY(), (((coords.getPhi() - 180) / 180) * Math.PI));
    }
    public Coord getPos()
    {
        return coord;
    }

    public RelativOdo()
    {
        coord = new Coord();
    }

    @Override
    public void readingsEvent(double x, double y, double phi, float vx, float vy, float omega, long sequence)
    {
        coord.setPosition(x, y, ((phi / Math.PI) * 180) + 180);
    }
}
