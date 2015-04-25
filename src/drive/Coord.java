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

    public double calcAngle(Coord actaulPos)
    {
        double angle =0;
        Coord diff = new Coord();
        diff = actaulPos.sub(this);

        if (diff.getX()
                > 0 && diff.getY() == 0)
        {
            angle = 0;
        }

        if (diff.getX()
                == 0 && diff.getY() > 0)
        {
            angle = 90;
        }

        if (diff.getX()
                < 0 && diff.getY() == 0)
        {
            angle = 180;
        }

        if (diff.getX()
                == 0 && diff.getY() < 0)
        {
            angle = 270;
        }

        if (diff.getX()
                > 0 && diff.getY() > 0)
        {
            angle = ((Math.atan(diff.getY() / diff.getX())) * 180 / Math.PI);
        }

        if (diff.getX()
                < 0 && diff.getY() > 0)
        {
            angle = ((Math.atan(diff.getY() / -diff.getX())) * 180 / Math.PI);

            angle = 180 - angle;
        }

        if ((diff.getX()
                < 0 && diff.getY() < 0))
        {
            angle = ((Math.atan(diff.getY() / diff.getX())) * 180 / Math.PI);

            angle = angle + 180;
        }

        if (diff.getX()
                > 0 && diff.getY() < 0)
        {
            angle = ((Math.atan(-diff.getY() / diff.getX())) * 180 / Math.PI);

            angle = 360 - angle;
        }

        return angle;
    }

    public double anglediff(Coord actual)
    {
        return this.calcAngle(actual) - actual.getPhi();
    }

    public boolean inRangeXY(Coord actual, double toleranz)
    {
        return (this.x - actual.getX() < toleranz && this.x - actual.getX() < -toleranz && this.y - actual.getY() < toleranz && this.y - actual.getY() < -toleranz);
    }

    public boolean inRangePhi(Coord actual, double toleranz)
    {
        return (this.phi -actual.getPhi() < toleranz && this.phi > -toleranz);
    }

    public boolean inRangePhi(Coord actual, double toleranz, double faktor)
    {
        return (this.phi -actual.getPhi() < toleranz*faktor && this.phi- actual.getPhi() > -toleranz*faktor);
    }
    
    @Override
    public String toString()
    {
        return "Data{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
    }

}
