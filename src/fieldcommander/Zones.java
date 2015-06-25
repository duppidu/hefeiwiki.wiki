/**
 * Beinhaltet ein Array indem die Eckpunkte von allen Zonen abgespeichert sind.
 * Die Koordinaten, die sich in der nähe der Bande befinden, sind mit einem
 * Offset versehen, so dass der Robi nicht in die Bande fährt. Diese Koordinaten
 * werden in der [Explorationsphase](ExploControll) verwendet.
 * 
*/
package fieldcommander;

import drive.Coord;

/**
 *
 * @author Felix Baertschi
 */
public class Zones
{

    private double initPhy;
    private int numZone = 25;//Number of Zones on the field
    private double length = 2;
    private double height = 1.5;
    private double offsetY = 0.3;
    private double offsetX = 0.3;

    private Coord[] coord;

    public Zones()
    {
        //Init Angle to Explore from
        initPhy = 135;
        //Init the Array of coord for the Zone edge Points
        coord = new Coord[numZone];

        coord[1] = new Coord(2, 0 + offsetY, initPhy);
        coord[2] = new Coord(2, 1.5, initPhy);
        coord[3] = new Coord(2, 3, initPhy);
        coord[4] = new Coord(2, 4.5, initPhy);
        coord[5] = new Coord(4, 0 + offsetY, initPhy);
        coord[6] = new Coord(4, 1.5, initPhy);
        coord[7] = new Coord(4, 3, initPhy);
        coord[8] = new Coord(4, 4.5, initPhy);
        coord[9] = new Coord(6 - offsetX, 0 + offsetY, initPhy);
        coord[10] = new Coord(6 - offsetX, 1.5, initPhy);
        coord[11] = new Coord(6 - offsetX, 3, initPhy);
        coord[12] = new Coord(6 - offsetX, 4.5, initPhy);
        coord[13] = new Coord(0, 0 + offsetY, initPhy);
        coord[14] = new Coord(0, 1.5, initPhy);
        coord[15] = new Coord(0, 3, initPhy);
        coord[16] = new Coord(0, 4.5, initPhy);
        coord[17] = new Coord(-2, 0 + offsetY, initPhy);
        coord[18] = new Coord(-2, 1.5, initPhy);
        coord[19] = new Coord(-2, 3, initPhy);
        coord[20] = new Coord(-2, 4.5, initPhy);
        coord[21] = new Coord(-4, 0 + offsetY, initPhy);
        coord[22] = new Coord(-4, 1.5, initPhy);
        coord[23] = new Coord(-4, 3, initPhy);
        coord[24] = new Coord(-4, 4.5, initPhy);

    }

    public Coord getCoord(int zone)
    {
        return coord[zone];
    }

    public int getNumZone()
    {
        return numZone;
    }

    public double getLength()
    {
        return length;
    }

    public double getHeight()
    {
        return height;
    }

    public double getOffsetY()
    {
        return offsetY;
    }

    public double getOffsetX()
    {
        return offsetX;
    }

    public static void main(String[] args)
    {
        String job;
        job = "1";
        System.out.println(!(job.isEmpty()));
    }

}
