/*
 * Wen das Signal "Robo in Position" = true und das Tag erkannt wurde, wird die aktuelle Koordinate
 * in der Entschprechenden Map hinterlegt.
 */
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coord;


/**
 *
 * @author Felix Baertschi
 */
public class Machine
{

    /**
     * Neue HashMap fuer Cyan und Magenta
     */
    
    Map<String,Coord>  hmCyan = new HashMap<>();
    Map<String,Coord> hmMagenta = new HashMap<>();



    public void initCoordMachine(int tagID, Coord coord)
    {
        
       
        
        switch(tagID)
        {
            /**
             * Speichern der Koordianten von Maschine Cyan
             */
            
            case 1: hmCyan.put("CS1In",coord); break;
            case 2: hmCyan.put("CS1Out", coord); break;
            case 17: hmCyan.put("CS2In", coord); break;
            case 18: hmCyan.put("CS2Out", coord); break;
            case 33: hmCyan.put("RS1In", coord); break;
            case 34: hmCyan.put("RS1Out", coord); break;
            case 177: hmCyan.put("RS2In", coord); break;
            case 178: hmCyan.put("RS2Out", coord); break;
            case 65: hmCyan.put("BSIn", coord); break;
            case 66: hmCyan.put("BSOut", coord); break;
            case 81: hmCyan.put("DSIn", coord); break;
            case 82: hmCyan.put("DSOut", coord); break;
       
        
        
            /**
             * Speichern von Maschine Magenta
             */
            case 97:  hmMagenta.put("CS1In", coord); break;
            case 98: hmMagenta.put("CS1Out", coord); break;
            case 133: hmMagenta.put("CS2In", coord); break;
            case 114: hmMagenta.put("CS2Out", coord); break;
            case 129: hmMagenta.put("RS1In", coord); break;
            case 130: hmMagenta.put("RS1Out", coord); break;
            case 145: hmMagenta.put("RS2In", coord); break;
            case 146: hmMagenta.put("RS2Out", coord); break;
            case 161: hmMagenta.put("BSIn", coord); break;
            case 162: hmMagenta.put("BSOut", coord); break;
            case 49: hmMagenta.put("DSIn", coord); break;
            case 50: hmMagenta.put("DSOut", coord); break;
            
                
        }
                

        
        

    }

    @Override
    public String toString()
    {
        return "Machine{" + "hmCyan=" + hmCyan + ", hmMagenta=" + hmMagenta + '}';
    }

 
    
    public static void main(String[] args)
    {
        Machine m1=new Machine();
        m1.initCoordMachine(1, new Coord(23,23,22));
        
       /* System.out.println(m1.hmCyan.toString());
        Coord c=m1.hmCyan.get("CS1In");
        System.out.println(c);*/
        
        System.out.println(m1.hmCyan.get("CS1In"));
        
        
    }

}
