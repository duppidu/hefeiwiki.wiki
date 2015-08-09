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
 *  Some Text
 * 
 * @author Felix Baertschi, Lukas Hofmann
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
    
     
   
/**
 * Uebergabewert Coord
 * Rückgabewert Zone als String
 * Die Felder werden  mit Hilfe von den statisch einprogrammierten Zonen
 * die in dem Array coord hiterlegt sind.
 * @param coord -Object Coord with Coords inside
 * @return  -a Zone as a String
 */
     public String zoneDetector(Coord coord)
    {
        
        if ((coord.getX() >= this.getCoord(1).getX()-this.getLength() && coord.getX() <= this.getCoord(1).getX()) && (coord.getY() >= this.getCoord(1).getY() && coord.getY() <= this.getCoord(1).getY()+this.getHeight()))//Zone Z1
        {
            return "Z1";
        } else if ((coord.getX() >= this.getCoord(2).getX()-this.getLength() && coord.getX() <= this.getCoord(2).getX()) && (coord.getY() > this.getCoord(2).getY() && coord.getY() <= this.getCoord(2).getY()+this.getHeight()))// Zone Z2
        {
            return "Z2";
        } else if ((coord.getX() >= this.getCoord(3).getX()-this.getLength() && coord.getX() <= this.getCoord(3).getX()) && (coord.getY() > this.getCoord(3).getY() && coord.getY() <= this.getCoord(3).getY()+this.getHeight()))// Zone Z3
        {
            return "Z3";
        } else if ((coord.getX() >= this.getCoord(4).getX()-this.getLength() && coord.getX() <= this.getCoord(4).getX()) && (coord.getY() > this.getCoord(4).getY() && coord.getY() <= this.getCoord(4).getY()+this.getHeight()))// Zone Z4
        {
            return "Z4";
        } else if ((coord.getX() > this.getCoord(5).getX()-this.getLength() && coord.getX() <= this.getCoord(5).getX()) && (coord.getY() >= this.getCoord(5).getY() && coord.getY() <= this.getCoord(5).getY()+this.getHeight()))// Zone Z5
        {
            return "Z5";
        } else if ((coord.getX() > this.getCoord(6).getX()-this.getLength() && coord.getX() <= this.getCoord(6).getX()) && (coord.getY() > this.getCoord(6).getY() && coord.getY() <= this.getCoord(6).getY()+this.getHeight()))// Zone Z6
        {
            return "Z6";
        } else if ((coord.getX() > this.getCoord(7).getX()-this.getLength() && coord.getX() <= this.getCoord(7).getX()) && (coord.getY() > this.getCoord(7).getY() && coord.getY() <= this.getCoord(7).getY()+this.getHeight()))// Zone Z7
        {
            return "Z7";
        } else if ((coord.getX() > this.getCoord(8).getX()-this.getLength() && coord.getX() <= this.getCoord(8).getX()) && (coord.getY() > this.getCoord(8).getY() && coord.getY() <= this.getCoord(8).getY()+this.getHeight()))// Zone Z8
        {
            return "Z8";
        } else if ((coord.getX() > this.getCoord(9).getX()-this.getLength() && coord.getX() <= this.getCoord(9).getX()) && (coord.getY() >= this.getCoord(9).getY() && coord.getY() <= this.getCoord(9).getY()+this.getHeight()))// Zone Z9
        {
            return "Z9";
        } else if ((coord.getX() > this.getCoord(10).getX()-this.getLength() && coord.getX() <= this.getCoord(10).getX()) && (coord.getY() > this.getCoord(10).getY() && coord.getY() <= this.getCoord(10).getY()+this.getHeight()))// Zone Z10
        {
            return "Z10";
        }else if ((coord.getX() > this.getCoord(11).getX()-this.getLength() && coord.getX() <= this.getCoord(11).getX()) && (coord.getY() > this.getCoord(11).getY() && coord.getY() <= this.getCoord(11).getY()+this.getHeight()))// Zone Z11
        {
            return "Z11";
        }else if ((coord.getX() > this.getCoord(12).getX()-this.getLength() && coord.getX() <= this.getCoord(12).getX()) && (coord.getY() > this.getCoord(12).getY() && coord.getY() <= this.getCoord(12).getY()+this.getHeight()))// Zone Z12
        {
            return "Z12";
        }else if ((coord.getX() >= this.getCoord(13).getX()-this.getLength() && coord.getX() <= this.getCoord(13).getX()) && (coord.getY() >= this.getCoord(13).getY() && coord.getY() <= this.getCoord(13).getY()+this.getHeight()))// Zone Z13
        {
            return "Z13";
        }else if ((coord.getX() >= this.getCoord(14).getX()-this.getLength() && coord.getX() <= this.getCoord(14).getX()) && (coord.getY() > this.getCoord(14).getY() && coord.getY() <= this.getCoord(14).getY()+this.getHeight()))// Zone Z14
        {
            return "Z14";
        }else if ((coord.getX() >= this.getCoord(15).getX()-this.getLength() && coord.getX() <= this.getCoord(15).getX()) && (coord.getY() > this.getCoord(15).getY() && coord.getY() <= this.getCoord(15).getY()+this.getHeight()))// Zone Z15
        {
            return "Z15";
        }else if ((coord.getX() >= this.getCoord(16).getX()-this.getLength() && coord.getX() <= this.getCoord(16).getX()) && (coord.getY() > this.getCoord(16).getY() && coord.getY() <= this.getCoord(16).getY()+this.getHeight()))// Zone Z16
        {
            return "Z16";
        }else if ((coord.getX() >= this.getCoord(17).getX()-this.getLength() && coord.getX() < this.getCoord(17).getX()) && (coord.getY() >= this.getCoord(17).getY() && coord.getY() <= this.getCoord(17).getY()+this.getHeight()))// Zone Z17
        {
            return "Z17";
        }else if ((coord.getX() >= this.getCoord(18).getX()-this.getLength() && coord.getX() < this.getCoord(18).getX()) && (coord.getY() > this.getCoord(18).getY() && coord.getY() <= this.getCoord(18).getY()+this.getHeight()))// Zone Z18
        {
            return "Z18";
        }else if ((coord.getX() >= this.getCoord(19).getX()-this.getLength() && coord.getX() < this.getCoord(19).getX()) && (coord.getY() > this.getCoord(19).getY() && coord.getY() <= this.getCoord(19).getY()+this.getHeight()))// Zone Z19
        {
            return "Z19";
        }else if ((coord.getX() >= this.getCoord(20).getX()-this.getLength() && coord.getX() < this.getCoord(20).getX()) && (coord.getY() > this.getCoord(20).getY() && coord.getY() <= this.getCoord(20).getY()+this.getHeight()))// Zone Z20
        {
            return "Z20";
        }else if ((coord.getX() >= this.getCoord(21).getX()-this.getLength() && coord.getX() < this.getCoord(21).getX()) && (coord.getY() >= this.getCoord(21).getY() && coord.getY() <= this.getCoord(21).getY()+this.getHeight()))// Zone Z21
        {
            return "Z21";
        }else if ((coord.getX() >= this.getCoord(22).getX()-this.getLength() && coord.getX() < this.getCoord(22).getX()) && (coord.getY() > this.getCoord(22).getY() && coord.getY() <= this.getCoord(22).getY()+this.getHeight()))// Zone Z22
        {
            return "Z22";
        }else if ((coord.getX() >= this.getCoord(23).getX()-this.getLength() && coord.getX() < this.getCoord(23).getX()) && (coord.getY() > this.getCoord(23).getY() && coord.getY() <= this.getCoord(23).getY()+this.getHeight()))// Zone Z23
        {
            return "Z23";
        }else if ((coord.getX() >= this.getCoord(24).getX()-this.getLength() && coord.getX() < this.getCoord(24).getX()) && (coord.getY() > this.getCoord(24).getY() && coord.getY() <= this.getCoord(24).getY()+this.getHeight()))// Zone Z24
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
        Zones z=new Zones();
        System.out.println(z.zoneDetector(new Coord(2,2,32)));
       
        
    }

}
