/**
 * Beinhaltet ein Array indem die Eckpunkte von allen Zonen abgespeichert sind.
 * Die Koordinaten, die sich in der nähe der Bande befinden, sind mit einem
 * Offset versehen, so dass der Robi nicht in die Bande fährt. Diese Koordinaten
 * werden in der [Explorationsphase](ExploControll) verwendet.
 * Der ZoneDedector giebt darueber Auskunft,  welche Koordinaten  sich in welcher Zone befinden.
 * Als Uebergabewert wird lediglich das Objekt "Coor" benoetigt und als Returnwert bekommt mann die aktuelle Zone als String zurueck
 * 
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
    Zones z = new Zones();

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
    
     
   

     public String zoneDedector(Coord coord)
    {
        
        if ((coord.getX() >= z.getCoord(1).getX()-z.getLength() && coord.getX() <= z.getCoord(1).getX()) && (coord.getY() >= z.getCoord(1).getY() && coord.getY() <= z.getCoord(1).getY()+z.getHeight()))//Zone Z1
        {
            return "Z1";
        } else if ((coord.getX() >= z.getCoord(2).getX()-z.getLength() && coord.getX() <= z.getCoord(2).getX()) && (coord.getY() > z.getCoord(2).getY() && coord.getY() <= z.getCoord(2).getY()+z.getHeight()))// Zone Z2
        {
            return "Z2";
        } else if ((coord.getX() >= z.getCoord(3).getX()-z.getLength() && coord.getX() <= z.getCoord(3).getX()) && (coord.getY() > z.getCoord(3).getY() && coord.getY() <= z.getCoord(3).getY()+z.getHeight()))// Zone Z3
        {
            return "Z3";
        } else if ((coord.getX() >= z.getCoord(4).getX()-z.getLength() && coord.getX() <= z.getCoord(4).getX()) && (coord.getY() > z.getCoord(4).getY() && coord.getY() <= z.getCoord(4).getY()+z.getHeight()))// Zone Z4
        {
            return "Z4";
        } else if ((coord.getX() > z.getCoord(5).getX()-z.getLength() && coord.getX() <= z.getCoord(5).getX()) && (coord.getY() >= z.getCoord(5).getY() && coord.getY() <= z.getCoord(5).getY()+z.getHeight()))// Zone Z5
        {
            return "Z5";
        } else if ((coord.getX() > z.getCoord(6).getX()-z.getLength() && coord.getX() <= z.getCoord(6).getX()) && (coord.getY() > z.getCoord(6).getY() && coord.getY() <= z.getCoord(6).getY()+z.getHeight()))// Zone Z6
        {
            return "Z6";
        } else if ((coord.getX() > z.getCoord(7).getX()-z.getLength() && coord.getX() <= z.getCoord(7).getX()) && (coord.getY() > z.getCoord(7).getY() && coord.getY() <= z.getCoord(7).getY()+z.getHeight()))// Zone Z7
        {
            return "Z7";
        } else if ((coord.getX() > z.getCoord(8).getX()-z.getLength() && coord.getX() <= z.getCoord(8).getX()) && (coord.getY() > z.getCoord(8).getY() && coord.getY() <= z.getCoord(8).getY()+z.getHeight()))// Zone Z8
        {
            return "Z8";
        } else if ((coord.getX() > z.getCoord(9).getX()-z.getLength() && coord.getX() <= z.getCoord(9).getX()) && (coord.getY() >= z.getCoord(9).getY() && coord.getY() <= z.getCoord(9).getY()+z.getHeight()))// Zone Z9
        {
            return "Z9";
        } else if ((coord.getX() > z.getCoord(10).getX()-z.getLength() && coord.getX() <= z.getCoord(10).getX()) && (coord.getY() > z.getCoord(10).getY() && coord.getY() <= z.getCoord(10).getY()+z.getHeight()))// Zone Z10
        {
            return "Z10";
        }else if ((coord.getX() > z.getCoord(11).getX()-z.getLength() && coord.getX() <= z.getCoord(11).getX()) && (coord.getY() > z.getCoord(11).getY() && coord.getY() <= z.getCoord(11).getY()+z.getHeight()))// Zone Z11
        {
            return "Z11";
        }else if ((coord.getX() > z.getCoord(12).getX()-z.getLength() && coord.getX() <= z.getCoord(12).getX()) && (coord.getY() > z.getCoord(12).getY() && coord.getY() <= z.getCoord(12).getY()+z.getHeight()))// Zone Z12
        {
            return "Z12";
        }else if ((coord.getX() >= z.getCoord(13).getX()-z.getLength() && coord.getX() <= z.getCoord(13).getX()) && (coord.getY() >= z.getCoord(13).getY() && coord.getY() <= z.getCoord(13).getY()+z.getHeight()))// Zone Z13
        {
            return "Z13";
        }else if ((coord.getX() >= z.getCoord(14).getX()-z.getLength() && coord.getX() <= z.getCoord(14).getX()) && (coord.getY() > z.getCoord(14).getY() && coord.getY() <= z.getCoord(14).getY()+z.getHeight()))// Zone Z14
        {
            return "Z14";
        }else if ((coord.getX() >= z.getCoord(15).getX()-z.getLength() && coord.getX() <= z.getCoord(15).getX()) && (coord.getY() > z.getCoord(15).getY() && coord.getY() <= z.getCoord(15).getY()+z.getHeight()))// Zone Z15
        {
            return "Z15";
        }else if ((coord.getX() >= z.getCoord(16).getX()-z.getLength() && coord.getX() <= z.getCoord(16).getX()) && (coord.getY() > z.getCoord(16).getY() && coord.getY() <= z.getCoord(16).getY()+z.getHeight()))// Zone Z16
        {
            return "Z16";
        }else if ((coord.getX() >= z.getCoord(17).getX()-z.getLength() && coord.getX() < z.getCoord(17).getX()) && (coord.getY() >= z.getCoord(17).getY() && coord.getY() <= z.getCoord(17).getY()+z.getHeight()))// Zone Z17
        {
            return "Z17";
        }else if ((coord.getX() >= z.getCoord(18).getX()-z.getLength() && coord.getX() < z.getCoord(18).getX()) && (coord.getY() > z.getCoord(18).getY() && coord.getY() <= z.getCoord(18).getY()+z.getHeight()))// Zone Z18
        {
            return "Z18";
        }else if ((coord.getX() >= z.getCoord(19).getX()-z.getLength() && coord.getX() < z.getCoord(19).getX()) && (coord.getY() > z.getCoord(19).getY() && coord.getY() <= z.getCoord(19).getY()+z.getHeight()))// Zone Z19
        {
            return "Z19";
        }else if ((coord.getX() >= z.getCoord(20).getX()-z.getLength() && coord.getX() < z.getCoord(20).getX()) && (coord.getY() > z.getCoord(20).getY() && coord.getY() <= z.getCoord(20).getY()+z.getHeight()))// Zone Z20
        {
            return "Z20";
        }else if ((coord.getX() >= z.getCoord(21).getX()-z.getLength() && coord.getX() < z.getCoord(21).getX()) && (coord.getY() >= z.getCoord(21).getY() && coord.getY() <= z.getCoord(21).getY()+z.getHeight()))// Zone Z21
        {
            return "Z21";
        }else if ((coord.getX() >= z.getCoord(22).getX()-z.getLength() && coord.getX() < z.getCoord(22).getX()) && (coord.getY() > z.getCoord(22).getY() && coord.getY() <= z.getCoord(22).getY()+z.getHeight()))// Zone Z22
        {
            return "Z22";
        }else if ((coord.getX() >= z.getCoord(23).getX()-z.getLength() && coord.getX() < z.getCoord(23).getX()) && (coord.getY() > z.getCoord(23).getY() && coord.getY() <= z.getCoord(23).getY()+z.getHeight()))// Zone Z23
        {
            return "Z23";
        }else if ((coord.getX() >= z.getCoord(24).getX()-z.getLength() && coord.getX() < z.getCoord(24).getX()) && (coord.getY() > z.getCoord(24).getY() && coord.getY() <= z.getCoord(24).getY()+z.getHeight()))// Zone Z24
        {
            return "Z24";
        }
        return null;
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
