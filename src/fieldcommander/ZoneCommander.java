/*
 * Der ZoneCommander giebt darueber Auskunft,  welche Koordinaten  sich in welcher Zone befinden.
 * Als Uebergabewert wird lediglich das Objekt "Coor" benoetigt und als Returnwert bekommt mann die aktuelle Zone als String zurueck
 */
package fieldcommander;

import drive.Coord;
import java.awt.Point;
import fieldcommander.Zones;

/**
 *
 * @author Felix Baertschi
 */
public class ZoneCommander
{

    Zones z = new Zones();
    private int i = 0;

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
     /*public static void main(String[] args)
    {
        ZoneCommander zc=new ZoneCommander();
        System.out.println(zc.zoneDedector(new Coord(-3,3,1)));
    }*/
}
