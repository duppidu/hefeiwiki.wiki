/**
 * In dieser Klasse, werden die fixen Koordinaten der Explorationsphase gesetzt.
 * Fuer jede Koordinate, wird ein neues Objekt bsp "coordsZ1" erzeugt. Das
 * Objekt beinhatet "x" "y" "phi" und wird in einer Map gespeichert. Der
 * Schlüssel ist der Name, der jeweiligen Zoone (Blatt). Die Koordinaten stammen
 * vom rechten, unteren ecken, der jeweiligen Zoone
 * 
*/
package fieldcommander;

import drive.Coord;

/**
 *
 * @author Felix Baertschi
 */
public class ExploCoords
{

    Coord[] zones = new Coord[25];

    public ExploCoords()
    {
        zones[1] = new Coord(2000, 0000, 315);
        zones[2] = new Coord(2000, 1500, 315);
        zones[3] = new Coord(2000, 3000, 315);
        zones[4] = new Coord(2000, 4500, 315);
        zones[5] = new Coord(4000, 0000, 315);
        zones[6] = new Coord(4000, 1500, 315);
        zones[7] = new Coord(4000, 3000, 315);
        zones[8] = new Coord(4000, 4500, 315);
        zones[9] = new Coord(6000, 0000, 315);
        zones[10] = new Coord(6000, 1500, 315);
        zones[11] = new Coord(6000, 3000, 315);
        zones[12] = new Coord(6000, 4500, 315);
        zones[13] = new Coord(0000, 0000, 315);
        zones[14] = new Coord(0000, 1500, 315);
        zones[15] = new Coord(0000, 3000, 315);
        zones[16] = new Coord(0000, 4500, 315);
        zones[17] = new Coord(-2000, 0000, 315);
        zones[18] = new Coord(-2000, 1500, 315);
        zones[19] = new Coord(-2000, 3000, 315);
        zones[20] = new Coord(-2000, 4500, 315);
        zones[21] = new Coord(-4000, 0000, 315);
        zones[22] = new Coord(-4000, 1500, 315);
        zones[23] = new Coord(-4000, 3000, 315);
        zones[24] = new Coord(-4000, 4500, 315);

    }
    
    

    public static void main(String[] args)
    {
        ExploCoords ce = new ExploCoords();
       


    }
}
