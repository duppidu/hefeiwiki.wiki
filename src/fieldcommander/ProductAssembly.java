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

   static List[] product = new ArrayList[4];

    int products;

    /**
     * Generieren von anz benötigten Arrays
     * Pro Product ein Array
     */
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
        
         

        ph.products = 2;
        ph.initProducts();

      
       

    }
}
