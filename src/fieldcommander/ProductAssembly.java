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

    List lc0 = new ArrayList();
    List lc1 = new ArrayList();
    List lc2 = new ArrayList();
    List lc3 = new ArrayList();

    private String products;

    public void products()
    {
        /**
         * Verwaltung von 4 verschiedenen Producten im Case
         */
        switch (products)
        {
            /**
             * Product "C0"
             */
            case "C0":
                lc0.add("BS");
                lc0.add("CS2");
                lc0.add("DS");
                
                break;
            /**
             * Product "C1"
             */
            case "C1":
                lc1.add("BS");
                lc1.add("RS1");
                lc1.add("CS1");
                lc1.add("DS");

                break;
            /**
             * Product "C2"
             */
            case "C2":
                lc2.add("BS");
                lc2.add("RS1");
                lc2.add("RS2");
                lc2.add("BS"); //zusaetzliche BS
                lc2.add("CS1");
                lc2.add("DS");

                break;
            /**
             * Product "C3"
             */
            case "C3":
                lc3.add("BS");
                lc3.add("RS1");
                lc3.add("RS2");
                lc3.add("BS");  //zusaetzliche BS
                lc3.add("RS2");
                lc3.add("BS");  //zusaetzliche BS
                lc3.add("RS2");
                lc3.add("BS");  //zusaetzliche BS
                lc3.add("RS2");
                lc3.add("CS2");
                lc3.add("DS");

                break;

            default:
                break;
        }
    }




    public static void main(String[] args)
    {
        ProductAssembly ph = new ProductAssembly();
        ph.products="C0";
        ph.products();
        ph.products="C1";
        ph.products();
        ph.products="C2";
        ph.products();
        ph.products="C3";
        ph.products();
        
       
        System.out.println(ph.lc0);
        System.out.println(ph.lc1);
        System.out.println(ph.lc2);
        System.out.println(ph.lc3);
        

    }
}
