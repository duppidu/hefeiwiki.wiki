/**
 * In dieser Klasse, werden die fixen Koordinaten der Explorationsphase gesetzt.
 * Die Koordinaten stammen vom rechten, unteren ecken, der jeweiligen Zoone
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

    public void ExploCoords()
    {
        zones[1] = new Coord(2, 0, 315);
        zones[2] = new Coord(2, 1.5, 315);
        zones[3] = new Coord(2, 3, 315);
        zones[4] = new Coord(2, 4.5, 315);
        zones[5] = new Coord(4, 0, 315);
        zones[6] = new Coord(4, 1.5, 315);
        zones[7] = new Coord(4, 3, 315);
        zones[8] = new Coord(4, 4.5, 315);
        zones[9] = new Coord(6, 0, 315);
        zones[10] = new Coord(6, 1.5, 315);
        zones[11] = new Coord(6, 3, 315);
        zones[12] = new Coord(6, 4.5, 315);
        zones[13] = new Coord(0, 0, 315);
        zones[14] = new Coord(0, 1.5, 315);
        zones[15] = new Coord(0, 3, 315);
        zones[16] = new Coord(0, 4.5, 315);
        zones[17] = new Coord(-2, 0, 315);
        zones[18] = new Coord(-2, 1.5, 315);
        zones[19] = new Coord(-2, 3, 315);
        zones[20] = new Coord(-2, 4.5, 315);
        zones[21] = new Coord(-4, 0, 315);
        zones[22] = new Coord(-4, 1.5, 315);
        zones[23] = new Coord(-4, 3, 315);
        zones[24] = new Coord(-4, 4.5, 315);

    }
    
   
    
    

    public static void main(String[] args)
    {
        ExploCoords ce = new ExploCoords();
        ce.ExploCoords();
       


    }
}
