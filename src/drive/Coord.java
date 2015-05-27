/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

import java.io.Serializable;

/**
 *
 * @author Bryan
 */
public class Coord implements Serializable
{

    private double x;
    private double y;
    private double phi;

    public Coord()
    {
    }

    public Coord(double x, double y, double phi)
    {
        setPosition(x, y, phi);
    }

    /**
     *
     * @param x
     * @param y
     * @param phi
     */
    public void setPosition(double x, double y, double phi)
    {
        this.x = x;
        this.y = y;
        this.phi = phi;
    }

    public double getX()
    {
        return x;
    }

    public double getY()
    {
        return y;
    }

    public double getPhi()
    {
        return phi;
    }

    public Coord sub(Coord pos)
    {
        return new Coord(this.x - pos.getX(), this.y - pos.getY(), this.phi - pos.getPhi());
    }

    public Coord add(Coord pos)
    {
        return new Coord(this.x + pos.getX(), this.y + pos.getY(), this.phi + pos.getPhi());
    }

    /**
     * Die calcAngle Methode berechnet aus der Positionsdifferenz (Zielposition - aktuelle Position) den
     * Ausrichtungswinkel und gibt diesen anschliessend zurueck. Diese wird für das Anfahren der neuen Position benoetigt.
     * Dafuer wird das Winkelkoordinatensystem in folgende vier Quadranten aufgeteilt: Quadrant 1 (1° bis 89°), Quadrant 2 (91° bis 179°),
     * Quadrant 3 (181° bis 269°) und Quadrant 4 (271° bis 359°) wobei die Fälle (0°, 90°, 180°, 270° und 360°) separat abgefangen sind.
     * @return
     */
    
    public double calcAngle(Coord actaulPos)
    {
        double angle = 0;
        Coord diff = new Coord();
        diff = this.sub(actaulPos);

        if (diff.getX() > 0 && diff.getY() == 0)    //Spezialfall 0°
        {
            angle = 0;
        }

        if (diff.getX() == 0 && diff.getY() > 0)    //Spezialfall 90°
        {
            angle = 90;
        }

        if (diff.getX() < 0 && diff.getY() == 0)    //Spezialfall 180°
        {
            angle = 180;
        }

        if (diff.getX() == 0 && diff.getY() < 0)    //Spezialfall 270°
        {
            angle = 270;
        }

        if (diff.getX() > 0 && diff.getY() > 0)     //Quadrant 1 (1° bis 89°)
        {
            angle = ((Math.atan(diff.getY() / diff.getX())) * 180 / Math.PI);
        }

        if (diff.getX() < 0 && diff.getY() > 0)     //Quadrant 2 (91° bis 179°)
        {
            angle = ((Math.atan(diff.getY() / -diff.getX())) * 180 / Math.PI);

            angle = 180 - angle;
        }

        if ((diff.getX() < 0 && diff.getY() < 0))   //Quadrant 3 (181° bis 269°)
        {
            angle = ((Math.atan(diff.getY() / diff.getX())) * 180 / Math.PI);

            angle = angle + 180;
        }

        if (diff.getX() > 0 && diff.getY() < 0)    //Quadrant 4 (271° bis 359°  
        {
            angle = ((Math.atan(-diff.getY() / diff.getX())) * 180 / Math.PI);

            angle = 360 - angle;
        }
        return angle - actaulPos.getPhi();
    }
    
    public boolean inRangeXY(Coord actual, double toleranz)
    {
        return (this.sub(actual).getX() < toleranz && this.sub(actual).getX() > -toleranz && this.sub(actual).getY() < toleranz && this.sub(actual).getY() > -toleranz);
    }

    public boolean inRangePhi(Coord actual, double toleranz)
    {
        return (this.phi - actual.getPhi() < toleranz && this.phi - actual.getPhi() > -toleranz || ((actual.getPhi() - this.phi) < (-360 + toleranz) || (actual.getPhi() - this.phi) > (360 - toleranz)));
    }
    
    public boolean inRangePhi(Coord actual, double toleranz, double faktor)
    {
        //return (((actual.getPhi()) < (toleranz * faktor) && (actual.getPhi()) > -(toleranz * faktor)) || (actual.getPhi()) < (-360 + toleranz * faktor) || (actual.getPhi()) > (360 - toleranz * faktor));
        return (((actual.getPhi() - this.phi) < (toleranz * faktor) && (actual.getPhi() - this.phi) > -(toleranz * faktor)) || (actual.getPhi() - this.phi) < (-360 + toleranz * faktor) || (actual.getPhi() - this.phi) > (360 - toleranz * faktor));
    }

    public boolean inTargetRangePhi(Coord actual, double toleranz, double faktor)
    {
        return (((actual.getPhi()) < (toleranz * faktor) && (actual.getPhi()) > -(toleranz * faktor)) || (actual.getPhi()) < (-360 + toleranz * faktor) || (actual.getPhi()) > (360 - toleranz * faktor));
        //return (((actual.getPhi() - this.phi) < (toleranz * faktor) && (actual.getPhi() - this.phi) > -(toleranz * faktor)) || (actual.getPhi() - this.phi) < (-360 + toleranz * faktor) || (actual.getPhi() - this.phi) > (360 - toleranz * faktor));
    }

    @Override
    public String toString()
    {
        return "Data{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
    }

}
