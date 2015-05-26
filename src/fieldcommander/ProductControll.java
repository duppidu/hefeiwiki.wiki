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

        /**
         * abarbeiten von einzelnen Schritten bis hin zum fertigen Produkt
         * Speichert die neue Coordinate zum anfahren in "coord" Als
         * übergabewert dient die Produkt Nummer (assignement)
         */
        switch (assignment)
        {

            case 0:
                pa.products = 0;
                pa.initProducts();
                
                for (int i = 0; i < pa.product[0].size(); i++)
                {
                      
                        coord = m.hmMachine.get(pa.product[0].get(i)).getCoord();
                        
                        System.out.println(pa.product[0].get(i));
                        System.out.println(coord);
                }

                break;

            case 1:
                pa.products = 1;
                pa.initProducts();
                for (int i = 0; i < pa.product[1].size(); i++)
                {
                        coord = m.hmMachine.get(pa.product[1].get(i)).getCoord();
                        System.out.println(pa.product[1].get(i));
                        System.out.println(coord);
                    

                }
                break;

            case 2:
                pa.products = 2;
                pa.initProducts();
                for (int i = 0; i < pa.product[2].size(); i++)
                {
                        coord = m.hmMachine.get(pa.product[2].get(i)).getCoord();
                        System.out.println(pa.product[2].get(i));
                        System.out.println(coord);
                    
                   
                }

                break;

            case 3:
                pa.products = 3;
                pa.initProducts();
                for (int i = 0; i < pa.product[3].size(); i++)
                {
                        coord = m.hmMachine.get(pa.product[3].get(i)).getCoord();
                        System.out.println(pa.product[3].get(i));
                        System.out.println(coord);
                    
                }

                break;

            default:
                break;
        }

    }

    public static void main(String[] args)
    {
        ProductControll pc = new ProductControll();
        ProductAssembly pa= new ProductAssembly();
        Machine m = new Machine();

      //  m.hmMachine.put("BSIn", (new Machine(new Coord(322, 392, 352), "blue", 1)));//Test
       // m.hmMachine.put("CS2In", (new Machine(new Coord(372, 332, 32), "yellow", 2)));//Test
        //m.hmMachine.put("DSIn", (new Machine(new Coord(325, 32, 332), "ret", 3)));//Test

      //  System.out.println(m.hmMachine.get(pa.product[0].get(1)).getCoord());
      //  pa.initProducts();
       // System.out.println(m.hmMachine.get("BSIn").getCoord());
        //System.out.println(pa.product[0].get(1));
        pc.assignment = 0;//case  auswählen
        pc.initAssignement();

    }
}
