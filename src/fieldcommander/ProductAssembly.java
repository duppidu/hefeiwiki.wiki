package fieldcommander;

import java.util.ArrayList;
import java.util.List;

/**
 * Die hier enthaltenen Listen beschreiben den zusammenbau (Komponente) der
 * einzelnen Produkte. Hier werden alle Maschinen in genau der Reihenfolge
 * aufgerufen, in der der Robie diese anfahren muss, um das entsprechende
 * Produkt fertigzustellen. Die Reihenfolge der Produkte die angefahren werden
 * müssen, werden Statisch einprogrammiert.
 *
 * @author Felix Baertschi, Lukas Hofmann
 */
public class ProductAssembly {

    static List[] product = new ArrayList[4];

    static int countBaseCS1=1;
    static int countBaseCS2=1;
    int products;

    /**
     * Abblilden der benötigten Produktstruktur in einem Array von Arraylisten
     *
     */
    public void initProdPlan() {

        for (int i = 0; i < 3; i++) {
            product[i] = new ArrayList();
        }

        if(countBaseCS1>=4)//Reset von BaseStation Reihenfolge
        {
        countBaseCS1=1;
        }
        if(countBaseCS2>=4)//Reset von BaseStation Reihenfolge
        {
        countBaseCS2=1;
        }
        /**
         * Verwaltung von 4 verschiedenen Producten im Case
         */
        switch (products) {
            /**
             * Product "C0"
             */
            case 0:
                product[0].add("CS2In"+countBaseCS2);//Zusätzliche Ablage.
                countBaseCS2++;//Count um alle 3 Ablagen nacheinander anzufahren.
                product[0].add("CS2In");//inc Cap holen
                product[0].add("CS2Out");
                product[0].add("CS2In");
                product[0].add("CS2Out");
                product[0].add("DSOut");

                break;
            /**
             * Product "C1"
             */
            case 1:
                product[1].add("BSIn");
                product[1].add("RS1In");
                product[1].add("RS1Out");
                product[1].add("CS1In");//Ablegen
                product[1].add("CS1In"+countBaseCS1);//Zusätzliche Base auf ablage.
                countBaseCS1++;//Count um alle 3 Ablagen nacheinander anzufahren.
                product[1].add("CS1In");
                product[1].add("CS1Out");
                product[1].add("DSOut");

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
                product[2].add("DSOut");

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
                product[3].add("DSOut");

                break;

            default:
                break;
        }
    }

    /**
     * Main Methode zum Stand alone Testen des Programm Teils Darin sind einige
     * Codezeilen zum Testen der einzelnen Klasse welche sonst nicht gebraucht
     * werden
     *
     * @param args
     */
    public static void main(String[] args) {
        ProductAssembly ph = new ProductAssembly();
        Mps m1 = new Mps();

        ph.products = 0;
        ph.initProdPlan();
        System.out.println(product[0].toString());
 

    }
}
