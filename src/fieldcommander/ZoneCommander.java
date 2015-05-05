/*
 * Der ZoneCommander giebt darueber Auskunft,  welche Koordinaten  sich in welcher Zone befinden.
 * Als Uebergabewert wird lediglich "x" "y" benoetigt und als Returnwert bekommt mann die aktuelle Zone als String zurueck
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

    private int zoneDedector(Coord coord)
    {

        for (int i = 0; i <= 25; i++) {
            if ((coord.getX() >= z.getCoord(i).getX() && coord.getX() <= z.getCoord(i).getX() + z.getLength())
                    && (coord.getY() >= z.getCoord(i).getY() && coord.getY() <= z.getCoord(i).getY() + z.getHeight()))//Zone Z1
            {
                return i;
            }
        }

        /* 
         } else if ((x >= 0 && x <= 2000) && (y > 1500 && y <= 3000))// Zone Z2
         {
         return "Z2";
         } else if ((x >= 0 && x <= 2000) && (y > 3000 && y <= 4500))// Zone Z3
         {
         return "Z3";
         } else if ((x >= 0 && x <= 2000) && (y > 4500 && y <= 6000))// Zone Z4
         {
         return "Z4";
         } else if ((x > 2000 && x <= 4000) && (y >= 0 && y <= 1500))// Zone Z5
         {
         return "Z5";
         } else if ((x > 2000 && x <= 4000) && (y > 1500 && y <= 3000))// Zone Z6
         {
         return "Z6";
         } else if ((x > 2000 && x <= 4000) && (y > 3000 && y <= 4500))// Zone Z7
         {
         return "Z7";
         } else if ((x > 2000 && x <= 4000) && (y > 4500 && y <= 6000))// Zone Z8
         {
         return "Z8";
         } else if ((x > 4000 && x <= 6000) && (y >= 0 && y <= 1500))// Zone Z9
         {
         return "Z9";
         } else if ((x > 4000 && x <= 6000) && (y > 1500 && y <= 3000))// Zone Z10
         {
         return "Z10";
         }else if ((x > 4000 && x <= 6000) && (y > 3000 && y <= 4500))// Zone Z11
         {
         return "Z11";
         }else if ((x > 4000 && x <= 6000) && (y > 4500 && y <= 6000))// Zone Z12
         {
         return "Z12";
         }else if ((x >= -2000 && x <= 0) && (y >= 0 && y <= 1500))// Zone Z13
         {
         return "Z13";
         }else if ((x >= -2000 && x <= 0) && (y > 1500 && y <= 3000))// Zone Z14
         {
         return "Z14";
         }else if ((x >= -2000 && x <= 0) && (y > 3000 && y <= 4500))// Zone Z15
         {
         return "Z15";
         }else if ((x >= -2000 && x <= 0) && (y > 4500 && y <= 6000))// Zone Z16
         {
         return "Z16";
         }else if ((x >= -4000 && x < -2000) && (y >= 0 && y <= 1500))// Zone Z17
         {
         return "Z17";
         }else if ((x >= -4000 && x < -2000) && (y > 1500 && y <= 3000))// Zone Z18
         {
         return "Z18";
         }else if ((x >= -4000 && x < -2000) && (y > 3000 && y <= 4500))// Zone Z19
         {
         return "Z19";
         }else if ((x >= -4000 && x < -2000) && (y > 4500 && y <= 6000))// Zone Z20
         {
         return "Z20";
         }else if ((x >= -6000 && x < -4000) && (y >= 0 && y <= 1500))// Zone Z21
         {
         return "Z21";
         }else if ((x >= -6000 && x < -4000) && (y > 1500 && y <= 3000))// Zone Z22
         {
         return "Z2";
         }else if ((x >= -6000 && x < -4000) && (y > 3000 && y <= 4500))// Zone Z23
         {
         return "Z23";
         }else if ((x >= -6000 && x < -4000) && (y > 4500 && y <= 6000))// Zone Z18
         {
         return "Z18";
         }
         return null;
         }*/
        return 0;

    }
}
