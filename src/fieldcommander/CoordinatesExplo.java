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
import drive.Coords;
/**
 *
 * @author Felix Baertschi
 */
public class CoordinatesExplo
{

    /**
     * Neue HashMap
     */
    Map hm = new HashMap();

    /**
     * Instanzieren von 24 Zoonen
     */
    Coords coordsZ1 = new Coords();
    Coords coordsZ2 = new Coords();
    Coords coordsZ3 = new Coords();
    Coords coordsZ4 = new Coords();
    Coords coordsZ5 = new Coords();
    Coords coordsZ6 = new Coords();
    Coords coordsZ7 = new Coords();
    Coords coordsZ8 = new Coords();
    Coords coordsZ9 = new Coords();
    Coords coordsZ10 = new Coords();
    Coords coordsZ11 = new Coords();
    Coords coordsZ12 = new Coords();
    Coords coordsZ13 = new Coords();
    Coords coordsZ14 = new Coords();
    Coords coordsZ15 = new Coords();
    Coords coordsZ16 = new Coords();
    Coords coordsZ17 = new Coords();
    Coords coordsZ18 = new Coords();
    Coords coordsZ19 = new Coords();
    Coords coordsZ20 = new Coords();
    Coords coordsZ21 = new Coords();
    Coords coordsZ22 = new Coords();
    Coords coordsZ23 = new Coords();
    Coords coordsZ24 = new Coords();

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
        CoordinatesExplo ce = new CoordinatesExplo();
        ce.initCoords();


    }
}
