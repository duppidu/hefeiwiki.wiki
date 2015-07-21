package cam;

import java.io.Serializable;

/**
 *
 * @author thomas.duppenthaler Falls On und Flashing beides False ist leuchtet
 * die Lampe nicht
 */
public class Lamps implements Serializable
{
    public boolean redOn = true,
            redFlashing = true,
            orangeOn = true,
            orangeFlashing = true,
            greenOn = true,
            greenFlashing = true;
    String status = "status unknown";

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
     * @return boolean
     */
    public boolean isRedOn()
    {
        return redOn;
    }

    /**
     * Rückgabe ob Rot blinkt
     *
     * @return boolean
     */
    public boolean isRedFlashing()
    {
        return redFlashing;
    }

    /**
     * Rückgabe ob Orange leuchtet
     *
     * @return boolean
     */
    public boolean isOrangeOn()
    {
        return orangeOn;
    }

    /**
     * Rückgabe ob Orange blinkt
     *
     * @return boolean
     */
    public boolean isOrangeFlashing()
    {
        return orangeFlashing;
    }

    /**
     * Rückgabe ob Grün leuchtet
     *
     * @return boolean
     */
    public boolean isGreenOn()
    {
        return greenOn;
    }

    /**
     * Rückgabe ob Grün blinkt
     *
     * @return boolean
     */
    public boolean isGreenFlashing()
    {
        return greenFlashing;
    }

    /**
     * Gibt den Status der Maschine zurück der über die Lampenerkennung
     * ermittelt wurde
     *
     * @return String mit dem Status der Maschine
     */
    public String getStatus()
    {

        //Die Maschine ist Hardware technisch offline und muss von einem Verantwortlichen resetet werden
        if (redOn == false && redFlashing == false && orangeOn == false && orangeFlashing == false && greenOn == false && greenFlashing == false)
        {
            status = "offline";
        } //Die Maschine ist ausser Betrieb
        else if (redOn == true)
        {
            status = "outOfOrder";
        } //Die Maschine ist bereit und funktioniert
        else if (greenOn == true)
        {
            status = "ready";
        } //Die Maschine hat einen Befehl erhalten und akzeptiert
        else if (greenFlashing == true)
        {
            status = "accepted";
        } //Die Maschine ist beschäftigt
        else if (orangeOn == true)
        {
            status = "busy";
        } //Die Maschine ist defekt
        else if (redFlashing == true && orangeFlashing == true)
        {
            status = "broken";
        } //Das erkannte Bild ist in der Produktion nicht möglich zu erhalten
        //Falls dies doch erkannt wird traf ein Fehler bei der Dedektierung ein.
        else
        {
            status = "notPosible";
        }
        return status;
    }

    /**
     * Schreibt das ganze Objekt in einen String
     *
     * @return String
     */
    @Override
    public String toString()
    {
        return "Lamps{" + "redOn=" + redOn + ", redFlashing=" + redFlashing + ", orangeOn=" + orangeOn + ", orangeFlashing=" + orangeFlashing + ", greenOn=" + greenOn + ", greenFlashing=" + greenFlashing + '}';
    }

}
