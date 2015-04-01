/*
 * Wen das Signal "Robo in Position" = true und das Tag erkannt wurde, wird die aktuelle Koordinate
 * in der Entschprechenden Map hinterlegt
 */
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coords;

/**
 *
 * @author Lukas Hofmann
 */
public class CoordinatesProduct
{

    private int tagID;

    /**
     * Neue HashMap fuer Cyan und Magenta
     */
    Map hmCyan = new HashMap();
    Map hmMagenta = new HashMap();

    /**
     * Instanzieren von 12 Maschinen Koordinaten (In/Out)
     */
    Coords coordsCS1In = new Coords();
    Coords coordsCS1Out = new Coords();
    Coords coordsCS2In = new Coords();
    Coords coordsCS2Out = new Coords();
    Coords coordsRS1In = new Coords();
    Coords coordsRS1Out = new Coords();
    Coords coordsRS2In = new Coords();
    Coords coordsRS2Out = new Coords();
    Coords coordsBSIn = new Coords();
    Coords coordsBSOut = new Coords();
    Coords coordsDSIn = new Coords();
    Coords coordsDSOut = new Coords();

    private void initCoordsStation(int tagID)
    {

        if (RoboInPosition = true)
        {
            /**
             * Speichern der Koordianten von Maschine Cyan
             */
            if (tagID == 1)// Tag 1
            {
                receve Koordianaten
                hmCyan.put("CS1In", coordsCS1In);
            } else if (tagID == 2)// Tag 2
            {
                recive Koordinaten
                hmCyan.put("CS1Out", coordsCS1Out);
            } else if (tagID == 17)// Tag 17
            {
                recive Koordinaten
                hmCyan.put("CS2In", coordsCS2In);
            } else if (tagID == 18)// Tag 18
            {
                recive Koordinaten
                hmCyan.put("CS2Out", coordsCS2Out);
            } else if (tagID == 33)// Tag 33
            {
                recive Koordinaten
                hmCyan.put("RS1In", coordsRS1In);
            } else if (tagID == 34)// Tag 34
            {
                recive Koordinaten
                hmCyan.put("RS1Out", coordsRS1Out);
            } else if (tagID == 177)// Tag 177
            {
                recive Koordinaten
                hmCyan.put("RS2In", coordsRS2In);
            } else if (tagID == 178)// Tag 178
            {
                recive Koordinaten
                hmCyan.put("RS2Out", coordsRS2Out);
            } else if (tagID == 65)// Tag 65
            {
                recive Koordinaten
                hmCyan.put("BSIn", coordsBSIn);
            } else if (tagID == 66)// Tag 66
            {
                recive Koordinaten
                hmCyan.put("BSOut", coordsBSOut);
            } else if (tagID == 81)//Tag 81
            {
                recive Koordinaten
                hmCyan.put("DSIn", coordsDSIn);
            } else if (tagID == 82)//Tag 82
            {
                recive Koordinaten
                hmCyan.put("DSOut", coordsDSOut);
            } /**
             * Speichern von Maschine Magenta
             */
            else if (tagID == 97)// Tag 97
            {
                recive Koordinaten
                hmMagenta.put("CS1In", coordsCS1In);
            } else if (tagID == 98)// Tag 98
            {
                recive Koordinaten
                hmMagenta.put("CS1Out", coordsCS1Out);
            } else if (tagID == 113)// Tag 113
            {
                recive Koordinaten
                hmMagenta.put("CS2In", coordsCS2In);
            } else if (tagID == 114)// Tag 114
            {
                recive Koordinaten
                hmMagenta.put("CS2Out", coordsCS2Out);
            } else if (tagID == 129)// Tag 129
            {
                recive Koordinaten
                hmMagenta.put("RS1In", coordsRS1In);
            } else if (tagID == 130)// Tag 130
            {
                recive Koordinaten
                hmMagenta.put("RS1Out", coordsRS1Out);
            } else if (tagID == 145)// Tag 145
            {
                recive Koordinaten
                hmMagenta.put("RS2In", coordsRS2In);
            } else if (tagID == 146)// Tag 146
            {
                recive Koordinaten
                hmMagenta.put("RS2Out", coordsRS2Out);
            } else if (tagID == 161)// Tag 161
            {
                recive Koordinaten
                hmMagenta.put("BSIn", coordsBSIn);
            } else if (tagID == 162)// Tag 162
            {
                recive Koordinaten
                hmMagenta.put("BSOut", coordsBSOut);
            } else if (tagID == 49)//Tag 49
            {
                recive Koordinaten
                hmMagenta.put("DSIn", coordsDSIn);
            } else if (tagID == 50)//Tag 50
            {
                recive Koordinaten
                hmMagenta.put("DSOut", coordsDSOut);
            }
        }

    }

}
