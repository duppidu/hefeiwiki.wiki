package drive;

import java.io.Serializable;

/**
 * Die Coord Klasse dient zur Datenübertragung über den Broker. Sie bietet
 * jedoch noch andere Funktionen an.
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
     * @author Bryan
     */
    public Coord()
    {
    }

    /**
     * Konstruktor mit Übergabewerten X,Y und Phi. Diese werden direkt mit
     * setPos(x, y, phi) gesetzt.
     *
     * @author Bryan
     * @param x
     * @param y
     * @param phi
     */
    public Coord(double x, double y, double phi)
    {
        setPos(x, y, phi);
    }

    /**
     * Setzt die X,Y und Phi Werte.
     *
     * @author Bryan
     * @param x
     * @param y
     * @param phi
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
     * @author Bryan
     * @return X Wert als Double
     */
    public double getX()
    {
        return x;
    }

    /**
     * Get Methode für Y Wert
     *
     * @author Bryan
     * @return Y Wert als Double
     */
    public double getY()
    {
        return y;
    }

    /**
     * Get Methode für Phi Wert
     *
     * @author Bryan
     * @return Phi Wert als Double
     */
    public double getPhi()
    {
        return phi;
    }

    /**
     * Set Methode für X Wert
     *
     * @author Bryan
     * @param x
     */
    public void setX(double x)
    {
        this.x = x;
    }

    /**
     * Set Methode für Y Wert
     *
     * @author Bryan
     * @param y
     */
    public void setY(double y)
    {
        this.y = y;
    }

    /**
     * Set Methode für Phi Wert
     *
     * @author Bryan
     * @param phi
     */
    public void setPhi(double phi)
    {
        this.phi = phi;
    }

    /**
     * Differenz zwischen den beiden Coord Klassen. Die Differenz zwischen zwei
     * Koordinaten werden berechnet.Die übergene Coord Klasse wird von der
     * aktuellen subtrahiert. Dabei können bei X und Y beliebige negative oder
     * positive Werte herauskommen, jedoch bei Phi nur von -360 bis 360.
     *
     * @author Bryan
     * @param coord
     * @return Coord Klasse mit den Differenzen.
     */
    public Coord sub(Coord coord)
    {
        return new Coord(this.x - coord.getX(), this.y - coord.getY(), this.phi - coord.getPhi());
    }

    /**
     * Berechnung des Winkels zwischen den beiden Coord Klassen. Die calcAngle
     * Methode berechnet aus der Positionsdifferenz (Zielposition - aktuelle
     * Position) den Ausrichtungswinkel und gibt diesen anschliessend zurueck.
     * Diese wird für das Anfahren der neuen Position benoetigt. Dafuer wird das
     * Winkelkoordinatensystem in folgende vier Quadranten aufgeteilt: Quadrant
     * 1 (1° bis 89°), Quadrant 2 (91° bis 179°), Quadrant 3 (181° bis 269°) und
     * Quadrant 4 (271° bis 359°) wobei die Fälle (0°, 90°, 180°, 270° und 360°)
     * separat abgefangen sind.
     *
     * @param coord
     * @return
     * @author Ramon
     */
    public double calcAngle(Coord coord)
    {
        double angle = 0;
        Coord diff = this.sub(coord);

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
     * @author Bryan
     * @param coord
     * @param toleranz
     * @return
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
     * @author Bryan
     * @param coord
     * @param tolerance
     * @return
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
     * @author Bryan
     * @param coord
     * @param toleranz
     * @param faktor
     * @return
     */
    public boolean inRangePhi(Coord coord, double toleranz, double faktor)
    {
        return inRangePhi(coord, toleranz * faktor);//Wurde noch nicht getestet. Wenn ok untere Zeile löschen.
//        return ((this.sub(coord).getPhi() < toleranz * faktor && this.sub(coord).getPhi() > -toleranz * faktor) || (this.sub(coord).getPhi() < -360 + toleranz * faktor || this.sub(coord).getPhi() > 360 - toleranz * faktor));
    }

    @Override
    public String toString()
    {
        return "Data{" + "x=" + x + ", y=" + y + ", phi=" + phi + '}';
    }

}
