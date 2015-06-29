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

    /**
     * Leerer Konstruktor
     *
     * @autor Bryan
     */
    public Coord()
    {
    }

    /**
     * Konstruktor mit Übergabewerten X,Y und Phi. Diese werden direkt mit
     * setPos(x, y, phi) gesetzt.
     *
     * @param x
     * @param y
     * @param phi
     * @autor Bryan
     */
    public Coord(double x, double y, double phi)
    {
        setPos(x, y, phi);
    }

    /**
     * Setzt die X,Y und Phi Werte.
     *
     * @param x
     * @param y
     * @param phi
     * @autor Bryan
     */
    public void setPos(double x, double y, double phi)
    {
        this.x = x;
        this.y = y;
        this.phi = phi;
    }

    /**
     * Get Methode für X Wert
     *
     * @return X Wert als Double
     * @autor Bryan
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get Methode für Y Wert
     *
     * @return Y Wert als Double
     * @autor Bryan
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get Methode für Phi Wert
     *
     * @return Phi Wert als Double
     * @autor Bryan
     */
    public double getPhi()
    {
        return phi;
    }

    /**
     * Set Methode für X Wert
     *
     * @param x
     * @autor Bryan
     */
    public void setX(double x)
    {
        this.x = x;
    }

    /**
     * Set Methode für Y Wert
     *
     * @param y
     * @autor Bryan
     */
    public void setY(double y)
    {
        this.y = y;
    }

    /**
     * Set Methode für Phi Wert
     *
     * @param phi
     * @autor Bryan
     */
    public void setPhi(double phi)
    {
        this.phi = phi;
    }

    /**
     * Die Differenz zwischen zwei Koordinaten werden berechnet.Die übergene
     * Coord Klasse wird von der aktuellen subtrahiert. Dabei können bei X und Y
     * beliebige negative oder positive Werte herauskommen, jedoch bei Phi nur
     * von -360 bis 360.
     *
     * @param coord
     * @return Coord Klasse mit den Differenzen.
     * @autor Bryan
     */
    public Coord sub(Coord coord)
    {
        return new Coord(this.x - coord.getX(), this.y - coord.getY(), this.phi - coord.getPhi());
    }
    /*
     public Coord add(Coord pos)
     {
     return new Coord(this.x + pos.getX(), this.y + pos.getY(), this.phi + pos.getPhi());
     }*/

    /**
     * Die calcAngle Methode berechnet aus der Positionsdifferenz (Zielposition
     * - aktuelle Position) den Ausrichtungswinkel und gibt diesen anschliessend
     * zurueck. Diese wird für das Anfahren der neuen Position benoetigt. Dafuer
     * wird das Winkelkoordinatensystem in folgende vier Quadranten aufgeteilt:
     * Quadrant 1 (1° bis 89°), Quadrant 2 (91° bis 179°), Quadrant 3 (181° bis
     * 269°) und Quadrant 4 (271° bis 359°) wobei die Fälle (0°, 90°, 180°, 270°
     * und 360°) separat abgefangen sind.
     *
     * @return
     * @autor Ramon
     */
    public double calcAngle(Coord coord)
    {
        double angle = 0;
        Coord diff = new Coord();
        diff = this.sub(coord);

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
        return angle;// - actual.getPhi();
    }

    /**
     * Prüft ob sich zwei Koordinaten innerhalb der übergebenen Toleranz
     * befinden. Dabei wird die Differenz der beiden berechnet und dann mit der
     * Toleranz geprüft. Diese Methode wird für die Werte X und Y verwendet.
     *
     * @param coord
     * @param toleranz
     * @return
     * @autor Bryan
     */
    public boolean inRangeXY(Coord coord, double toleranz)
    {
        return (this.sub(coord).getX() < toleranz && this.sub(coord).getX() > -toleranz && this.sub(coord).getY() < toleranz && this.sub(coord).getY() > -toleranz);
    }

    /**
     * Prüft ob sich zwei Winkel innerhalb der übergebenen Toleranz befinden.
     * Dabei wird die Differanz der beiden berechnet und dann mit der Toleranz
     * geprüft. Die Differenz von 360° - Toleranz und -360° + Toleranz wird
     * ebenfals überprüft.
     *
     * @param coord
     * @param tolerance
     * @return
     * @autor Bryan
     */
    public boolean inRangePhi(Coord coord, double tolerance)
    {
        return (this.sub(coord).getPhi() < tolerance && this.sub(coord).getPhi() > -tolerance || (this.sub(coord).getPhi() < -360 + tolerance || this.sub(coord).getPhi() > 360 - tolerance));
    }

    /**
     * Prüft ob sich zwei Winkel innerhalb der übergebenen Toleranz, diese wird
     * durch den übergebenen Faktor multipliziert, befinden. Dabei wird die
     * Differanz der beiden berechnet und dann mit der Toleranz * Faktor
     * geprüft. Die Differenz von 360° - Toleranz * Faktor und -360° + Toleranz
     * * Faktor wird ebenfals überprüft
     *
     * @param coord
     * @param toleranz
     * @param faktor
     * @return
     * @autor Bryan
     */
    public boolean inRangePhi(Coord coord, double toleranz, double faktor)
    {
        return ((this.sub(coord).getPhi() < toleranz * faktor && this.sub(coord).getPhi() > -toleranz * faktor) || (this.sub(coord).getPhi() < -360 + toleranz * faktor || this.sub(coord).getPhi() > 360 - toleranz * faktor));
    }

    /**
     * Wird nicht mehr benötigt.
     * @param actual
     * @param toleranz
     * @param faktor
     * @return 
     * @autor Bryan
     */
//    public boolean targetAlignInRange(Coord actual, double toleranz, double faktor)
//    {
//        return (((actual.getPhi()) < (toleranz * faktor) && (actual.getPhi()) > -(toleranz * faktor)) || (actual.getPhi()) < (-360 + toleranz * faktor) || (actual.getPhi()) > (360 - toleranz * faktor));
//    }

    @Override
    public String toString()
    {
        return "Data{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
    }

}
