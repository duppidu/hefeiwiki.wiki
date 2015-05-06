/*
 * 
 */
package fieldcommander;

import drive.Coord;
import main.Cfg;

public class ProductControll
{

    private int assignment;

    public void initAssignement()
    {

        ProductAssembly pa = new ProductAssembly();
        Machine m=new Machine();
        

        String Team=main.Main.cfg.teamColor;
        
/**
 * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt
 */
        switch (assignment)
        {

            case 0:
                pa.products = 0;
                pa.initProducts();
                for (int i = 0; i <pa.product[0].size()  ; i++)
                {
                   // System.out.println(pa.product[0].get(i));
                   // m.hm.get(pa.product[0].get(i));
                    System.out.println(m.hmMagenta.get(pa.product[0].get(i)+""));
                    
                }

                break;

            case 1:
                pa.products = 1;
                pa.initProducts();
                for (int i = 0; i < pa.product[1].size(); i++)
                {
                    if(main.Main.cfg.teamColor.equalsIgnoreCase("Magenta"))
                    {
                        System.out.println("magena");
                    }else//Cyan
                    {
                        System.out.println("cyan");
                    }
                   // System.out.println(pa.product[1].get(i));
                    
                   
               
                    
                
                }
                break;

            case 2:
                pa.products = 2;
                pa.initProducts();
                for (int i = 0; i < pa.product[2].size(); i++)
                {
                    System.out.println(pa.product[2].get(i));
                }

                break;

            case 3:
                pa.products = 3;
                pa.initProducts();
                for (int i = 0; i < pa.product[3].size(); i++)
                {
                    System.out.println(pa.product[3].get(i));
                }

                break;

            default:
                break;
        }

    }

    public static void main(String[] args)
    {
        ProductControll pc = new ProductControll();
        Machine m=new Machine();
        ProductAssembly pa = new ProductAssembly();
        
        

        m.initCoordMachine(1, new Coord(23,23,67));
        m.initCoordMachine(2, new Coord(42,233,23));
        m.initCoordMachine(17, new Coord(223,223,232));
        m.initCoordMachine(18, new Coord(54,2453,4));
        m.initCoordMachine(33, new Coord(987,26433,65));
        m.initCoordMachine(34, new Coord(76,253,252));
        m.initCoordMachine(177, new Coord(5,4,242));
        m.initCoordMachine(178, new Coord(2533,253,222));
        m.initCoordMachine(65, new Coord(23,6,22));
        m.initCoordMachine(66, new Coord(65,65,22));
        m.initCoordMachine(81, new Coord(566,88,0));
        m.initCoordMachine(82, new Coord(2,42,5));
        
        
       pc.assignment=1;//case 3 auswählen
       pc.initAssignement();

      // System.out.println(m.toString());
        
        

    }
}
