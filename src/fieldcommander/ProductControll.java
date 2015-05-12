/*
 * 
 */
package fieldcommander;

import drive.Coord;

public class ProductControll
{
    

    private int assignment, res = 0;
    Coord coord = null;
    

    public void initAssignement()
    {

        ProductAssembly pa = new ProductAssembly();
        Machine m = new Machine();
        
        

        /*Zum Testen*/
        m.initCoordMachine(1, new Coord(23, 23, 67));
        m.initCoordMachine(2, new Coord(42, 233, 23));
        m.initCoordMachine(17, new Coord(223, 223, 232));
        m.initCoordMachine(18, new Coord(54, 2453, 4));
        m.initCoordMachine(33, new Coord(987, 26433, 65));
        m.initCoordMachine(34, new Coord(76, 253, 252));
        m.initCoordMachine(177, new Coord(5, 4, 242));
        m.initCoordMachine(178, new Coord(2533, 253, 222));
        m.initCoordMachine(65, new Coord(23, 6, 22));
        m.initCoordMachine(66, new Coord(65, 65, 22));
        m.initCoordMachine(81, new Coord(566, 88, 0));
        m.initCoordMachine(82, new Coord(2, 42, 5));

        m.initCoordMachine(97, new Coord(23, 23, 22));
        m.initCoordMachine(98, new Coord(243, 23, 22));
        m.initCoordMachine(133, new Coord(273, 283, 22));
        m.initCoordMachine(114, new Coord(223, 23, 2));
        m.initCoordMachine(129, new Coord(23, 243, 22));
        m.initCoordMachine(130, new Coord(23, 3, 22));
        m.initCoordMachine(145, new Coord(23, 243, 22));
        m.initCoordMachine(146, new Coord(23, 223, 232));
        m.initCoordMachine(161, new Coord(263, 23, 252));
        m.initCoordMachine(162, new Coord(213, 243, 242));
        m.initCoordMachine(49, new Coord(223, 23, 222));
        m.initCoordMachine(50, new Coord(3, 233, 212));

        /**
         * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt
         */
        switch (assignment)
        {

            case 0:
                pa.products = 0;
                pa.initProducts();
                for (int i = 0; i < pa.product[0].size(); i++)
                {
                   if (main.Main.cfg.teamColor.equalsIgnoreCase("Magenta"))//Magenta
                    {
                        coord = m.hmMagenta.get(pa.product[0].get(i));
                        System.out.println(pa.product[0].get(i));
                        System.out.println(coord);
                    } else//Cyan
                    {
                        coord = m.hmCyan.get(pa.product[0].get(i));
                        System.out.println(pa.product[0].get(i));
                        System.out.println(coord);
                    }

                }

                break;

            case 1:
                pa.products = 1;
                pa.initProducts();
                for (int i = 0; i < pa.product[1].size(); i++)
                {
                    if (main.Main.cfg.teamColor.equalsIgnoreCase("Magenta"))//Magenta
                    {
                        coord = m.hmMagenta.get(pa.product[1].get(i));
                        System.out.println(pa.product[1].get(i));
                        System.out.println(coord);
                    } else//Cyan
                    {
                        coord = m.hmCyan.get(pa.product[1].get(i));
                        System.out.println(pa.product[1].get(i));
                        System.out.println(coord);
                    }

                }
                break;

            case 2:
                pa.products = 2;
                pa.initProducts();
                for (int i = 0; i < pa.product[2].size(); i++)
                {
                    if (main.Main.cfg.teamColor.equalsIgnoreCase("Magenta"))//Magenta
                    {
                        coord = m.hmMagenta.get(pa.product[2].get(i));
                        System.out.println(pa.product[2].get(i));
                        System.out.println(coord);
                    } else//Cyan
                    {
                        coord = m.hmCyan.get(pa.product[2].get(i));
                        System.out.println(pa.product[2].get(i));
                        System.out.println(coord);
                    }
                }

                break;

            case 3:
                pa.products = 3;
                pa.initProducts();
                for (int i = 0; i < pa.product[3].size(); i++)
                {
                    if (main.Main.cfg.teamColor.equalsIgnoreCase("Magenta"))//Magenta
                    {
                        coord = m.hmMagenta.get(pa.product[3].get(i));
                        System.out.println(pa.product[3].get(i));
                        System.out.println(coord);
                    } else//Cyan
                    {
                        coord = m.hmCyan.get(pa.product[3].get(i));
                        System.out.println(pa.product[3].get(i));
                        System.out.println(coord);
                    }
                }

                break;

            default:
                break;
        }
        
    }

    public static void main(String[] args)
    {
        ProductControll pc = new ProductControll();
      

        
        pc.assignment = 3;//case  auswählen
        pc.initAssignement();
     
        
    }
}
