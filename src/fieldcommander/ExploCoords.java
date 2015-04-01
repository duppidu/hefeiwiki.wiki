/**
 * In dieser Klasse, werden die fixen Koordinaten der Explorationsphase gesetzt.
 * Fuer jede Koordinate, wird ein neues Objekt bsp "coordsZ1" erzeugt. Das
 * Objekt beinhatet "x" "y" "phi" und wird in einer Map gespeichert. Der
 * Schlüssel ist der Name, der jeweiligen Zoone (Blatt). Die Koordinaten stammen
 * vom rechten, unteren ecken, der jeweiligen Zoone
 * 
*/
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coord;
/**
 *
 * @author Felix Baertschi
 */
public class ExploCoords
{

    /**
     * Neue HashMap
     */
    Map hm = new HashMap();

    /**
     * Instanzieren von 24 Zoonen
     */
    Coord coordsZ1 = new Coord();
    Coord coordsZ2 = new Coord();
    Coord coordsZ3 = new Coord();
    Coord coordsZ4 = new Coord();
    Coord coordsZ5 = new Coord();
    Coord coordsZ6 = new Coord();
    Coord coordsZ7 = new Coord();
    Coord coordsZ8 = new Coord();
    Coord coordsZ9 = new Coord();
    Coord coordsZ10 = new Coord();
    Coord coordsZ11 = new Coord();
    Coord coordsZ12 = new Coord();
    Coord coordsZ13 = new Coord();
    Coord coordsZ14 = new Coord();
    Coord coordsZ15 = new Coord();
    Coord coordsZ16 = new Coord();
    Coord coordsZ17 = new Coord();
    Coord coordsZ18 = new Coord();
    Coord coordsZ19 = new Coord();
    Coord coordsZ20 = new Coord();
    Coord coordsZ21 = new Coord();
    Coord coordsZ22 = new Coord();
    Coord coordsZ23 = new Coord();
    Coord coordsZ24 = new Coord();

    /**
     * Funktion zum initialisieren von den Koordinaten in der Explorationsphase
     */
    private void initCoords()
    {
        /**
         * Setzen von fixen Koordinaten
         */
        coordsZ1.setPosition(2000, 0000, 315);
        coordsZ2.setPosition(2000, 1500, 315);
        coordsZ3.setPosition(2000, 3000, 315);
        coordsZ4.setPosition(2000, 4500, 315);
        coordsZ5.setPosition(4000, 0000, 315);
        coordsZ6.setPosition(4000, 1500, 315);
        coordsZ7.setPosition(4000, 3000, 315);
        coordsZ8.setPosition(4000, 4500, 315);
        coordsZ9.setPosition(6000, 0000, 315);
        coordsZ10.setPosition(6000, 1500, 315);
        coordsZ11.setPosition(6000, 3000, 315);
        coordsZ12.setPosition(6000, 4500, 315);
        coordsZ13.setPosition(0000, 0000, 315);
        coordsZ14.setPosition(0000, 1500, 315);
        coordsZ15.setPosition(0000, 3000, 315);
        coordsZ16.setPosition(0000, 4500, 315);
        coordsZ17.setPosition(-2000, 0000, 315);
        coordsZ18.setPosition(-2000, 1500, 315);
        coordsZ19.setPosition(-2000, 3000, 315);
        coordsZ20.setPosition(-2000, 4500, 315);
        coordsZ21.setPosition(-4000, 0000, 315);
        coordsZ22.setPosition(-4000, 1500, 315);
        coordsZ23.setPosition(-4000, 3000, 315);
        coordsZ24.setPosition(-4000, 4500, 315);

        /**
         * Koordinaten speichern in Map
         */
        hm.put("Z1", coordsZ1);
        hm.put("Z2", coordsZ2);
        hm.put("Z3", coordsZ3);
        hm.put("Z4", coordsZ4);
        hm.put("Z5", coordsZ5);
        hm.put("Z6", coordsZ6);
        hm.put("Z7", coordsZ7);
        hm.put("Z8", coordsZ8);
        hm.put("Z9", coordsZ9);
        hm.put("Z10", coordsZ10);
        hm.put("Z11", coordsZ11);
        hm.put("Z12", coordsZ12);
        hm.put("Z13", coordsZ13);
        hm.put("Z14", coordsZ14);
        hm.put("Z15", coordsZ15);
        hm.put("Z16", coordsZ16);
        hm.put("Z17", coordsZ17);
        hm.put("Z18", coordsZ18);
        hm.put("Z19", coordsZ19);
        hm.put("Z20", coordsZ20);
        hm.put("Z21", coordsZ21);
        hm.put("Z22", coordsZ22);
        hm.put("Z23", coordsZ23);
        hm.put("Z24", coordsZ24);

    }
    
    
    
    

    

    public static void main(String[] args)
    {
        ExploCoords ce = new ExploCoords();
        ce.initCoords();


    }
}
