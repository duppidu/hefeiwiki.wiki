/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package cam.colorDetection;

import java.io.Serializable;

/**
 *
 * @author thomas.duppenthaler Falls On und Flashing beides False ist leuchtet
 * die Lampe nicht
 */
public class Lamps implements Serializable
{
    boolean redOn, redFlashing, orangeOn, orangeFlashing, greenOn, greenFlashing;

    /**
     * Konstruktor bei welchem alle werte mitgegeben werden können. Dieser wird
     * zum speichern der gesammten Lampensäule verwendent
     *
     * @param redOn Rot leuchtet
     * @param redFlashing Rot blinkt
     * @param orangeOn Orange leuchtet
     * @param orangeFlashing Orange blinkt
     * @param greenOn Grün leuchtet
     * @param greenFlashing Grün blinkt
     */
    public Lamps(boolean redOn, boolean redFlashing, boolean orangeOn, boolean orangeFlashing, boolean greenOn, boolean greenFlashing)
    {
        this.redOn = redOn;
        this.redFlashing = redFlashing;
        this.orangeOn = orangeOn;
        this.orangeFlashing = orangeFlashing;
        this.greenOn = greenOn;
        this.greenFlashing = greenFlashing;
    }

    /**
     * Lehrer Konstruktor
     */
    public Lamps()
    {

    }

    /**
     * Setzt die Rote Lampe auf leuchten oder nicht leuchten
     *
     * @param redOn Rot leuchtet wenn true
     */
    public void setRedOn(boolean redOn)
    {
        this.redOn = redOn;
    }

    /**
     * Setzt die Rote Lampe auf blinken
     *
     * @param redFlashing Rot blinkt wenn true
     */
    public void setRedFlashing(boolean redFlashing)
    {
        this.redFlashing = redFlashing;
    }

    /**
     * Setzt die Orange Lampe auf leuchten oder nicht leuchten
     *
     * @param orangeOn Orange leuchtet wenn true
     */
    public void setOrangeOn(boolean orangeOn)
    {
        this.orangeOn = orangeOn;
    }

    /**
     * Setzt die Orange Lampe auf blinken
     *
     * @param orangeFlashing Orange blinkt wenn true
     */
    public void setOrangeFlashing(boolean orangeFlashing)
    {
        this.orangeFlashing = orangeFlashing;
    }

    /**
     * Setzt die Grüne Lampe auf leuchten oder nicht leuchten
     *
     * @param greenOn Grün leuchtet wenn true
     */
    public void setGreenOn(boolean greenOn)
    {
        this.greenOn = greenOn;
    }

    /**
     * Setzt die Orange Lampe auf blinken
     *
     * @param greenFlashing Grün blinkt wenn true
     */
    public void setGreenFlashing(boolean greenFlashing)
    {
        this.greenFlashing = greenFlashing;
    }

    /**
     * Rückgabe ob Rot leuchtet
     *
     * @return
     */
    public boolean isRedOn()
    {
        return redOn;
    }

    /**
     * Rückgabe ob Rot blinkt
     *
     * @return
     */
    public boolean isRedFlashing()
    {
        return redFlashing;
    }

    /**
     * Rückgabe ob Orange leuchtet
     *
     * @return
     */
    public boolean isOrangeOn()
    {
        return orangeOn;
    }

    /**
     * Rückgabe ob Orange blinkt
     *
     * @return
     */
    public boolean isOrangeFlashing()
    {
        return orangeFlashing;
    }

    /**
     * Rückgabe ob Grün leuchtet
     *
     * @return
     */
    public boolean isGreenOn()
    {
        return greenOn;
    }

    /**
     * Rückgabe ob Grün blinkt
     *
     * @return
     */
    public boolean isGreenFlashing()
    {
        return greenFlashing;
    }

    /**
     * Schreibt das ganze Objekt in einen String
     *
     * @return
     */
    @Override
    public String toString()
    {
        return "Lamps{" + "redOn=" + redOn + ", redFlashing=" + redFlashing + ", orangeOn=" + orangeOn + ", orangeFlashing=" + orangeFlashing + ", greenOn=" + greenOn + ", greenFlashing=" + greenFlashing + '}';
    }

}
