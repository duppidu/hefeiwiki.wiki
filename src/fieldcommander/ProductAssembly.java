/*
 * Verwaltung von Produkte-Typen
 * Hier wird zugewiesen welche Maschienen in welcher Reienfolge 
 * benötigt werden, um das jeweilige Product zu erstellen.
 */
package fieldcommander;

import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author Felix Baertschi
 */
public class ProductAssembly
{

    List[] product = new List[4];

    private int products;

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
                product[0].add("BS");
                product[0].add("CS2");//inc Cap holen
                product[0].add("DS");

                break;
            /**
             * Product "C1"
             */
            case 1:
                product[1].add("BS");
                product[1].add("RS1");
                product[1].add("CS1");//inc Cap holen
                product[1].add("DS");

                break;
            /**
             * Product "C2"
             */
            case 2:
                product[2].add("BS");
                product[2].add("RS1");
                product[2].add("RS2");
                product[2].add("BS");//zusaetzliche BS
                product[2].add("CS1");//inc Cap holen
                product[2].add("DS");

                break;
            /**
             * Product "C3"
             */
            case 3:
                product[3].add("BS");
                product[3].add("RS1");
                product[3].add("RS2");
                product[3].add("BS");//zusaetzliche BS
                product[3].add("RS2");
                product[3].add("BS");//zusaetzliche BS
                product[3].add("RS2");
                product[3].add("BS");//zusaetzliche BS
                product[3].add("RS2");
                product[3].add("CS2");//inc Cap holen
                product[3].add("DS");

                break;

            default:
                break;
        }
    }

    public static void main(String[] args)
    {
        ProductAssembly ph = new ProductAssembly();

        ph.products = 2;
        ph.initProducts();

        System.out.println(ph.product[0]);
        System.out.println(ph.product[1]);
        System.out.println(ph.product[2]);
        System.out.println(ph.product[3]);

    }
}
