/*
 * Verwaltung von Produkte-Typen
 * Hier wird zugewiesen welche Maschienen in welcher Reienfolge 
 * benötigt werden, um das jeweilige Product zu erstellen.
 */
package fieldcommander;

import drive.Coord;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Felix Baertschi
 */
public class ProductAssembly
{

    List[] product = new List[4];

    int products;

    public void initProducts()
    {

        for (int i = 0; i < 4; i++)
        {
            product[i] = new ArrayList();
        }

        /**
         * Verwaltung von 4 verschiedenen Producten im Case
         */
        switch (products)
        {
            /**
             * Product "C0"
             */
            case 0:
                product[0].add("BSIn");
                product[0].add("CS2In");//inc Cap holen
                product[0].add("DSIn");

                break;
            /**
             * Product "C1"
             */
            case 1:
                product[1].add("BSIn");
                product[1].add("RS1In");
                product[1].add("CS1In");//inc Cap holen
                product[1].add("DSIn");

                break;
            /**
             * Product "C2"
             */
            case 2:
                product[2].add("BSIn");
                product[2].add("RS1In");
                product[2].add("RS2In");
                product[2].add("BSIn");//zusaetzliche BS
                product[2].add("CS1In");//inc Cap holen
                product[2].add("DSIn");

                break;
            /**
             * Product "C3"
             */
            case 3:
                product[3].add("BSIn");
                product[3].add("RS1In");
                product[3].add("RS2In");
                product[3].add("BSIn");//zusaetzliche BS
                product[3].add("RS2In");
                product[3].add("BSIn");//zusaetzliche BS
                product[3].add("RS2In");
                product[3].add("BSIn");//zusaetzliche BS
                product[3].add("RS2In");
                product[3].add("CS2In");//inc Cap holen
                product[3].add("DSIn");

                break;

            default:
                break;
        }
    }

    public static void main(String[] args)
    {
        ProductAssembly ph = new ProductAssembly();
        Machine m1=new Machine();
        
         m1.initCoordMachine(97, new Coord(23,23,22));
         m1.initCoordMachine(98, new Coord(243,23,22));
         m1.initCoordMachine(133, new Coord(273,283,22));
         m1.initCoordMachine(114, new Coord(223,23,2));
         m1.initCoordMachine(129, new Coord(23,243,22));
         m1.initCoordMachine(130, new Coord(23,3,22));
         m1.initCoordMachine(145, new Coord(23,243,22));
         m1.initCoordMachine(146, new Coord(23,223,232));
         m1.initCoordMachine(161, new Coord(263,23,252));
         m1.initCoordMachine(162, new Coord(213,243,242));
         m1.initCoordMachine(49, new Coord(223,23,222));
         m1.initCoordMachine(50, new Coord(3,233,212));

        ph.products = 2;
        ph.initProducts();

      
       

    }
}
