/*
 * Wen das Signal "Robo in Position" = true und das Tag erkannt wurde, wird die aktuelle Koordinate
 * in der Entschprechenden Map hinterlegt.
 */
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coords;

/**
 *
 * @author Felix Baertschi
 */
public class Machine
{

    /**
     * Neue HashMap fuer Cyan und Magenta
     */
    Map<String,Coords> hmCyan = new HashMap<>();
    Map<String,Coords> hmMagenta = new HashMap<>();



    private void initCoordsMachine(int tagID, double x, double y, double phi)
    {

        if (true == true)
        {
            /**
             * Speichern der Koordianten von Maschine Cyan
             */
            if (tagID == 1)// Tag 1
            {
                hmCyan.put("CS1In", new Coords(x,y,phi));
            } else if (tagID == 2)// Tag 2
            {
                
                hmCyan.put("CS1Out", new Coords(x,y,phi));
            } else if (tagID == 17)// Tag 17
            {
                hmCyan.put("CS2In", new Coords(x,y,phi));
            } else if (tagID == 18)// Tag 18
            {
                hmCyan.put("CS2Out", new Coords(x,y,phi));
            } else if (tagID == 33)// Tag 33
            {
                hmCyan.put("RS1In", new Coords(x,y,phi));
            } else if (tagID == 34)// Tag 34
            {
                hmCyan.put("RS1Out", new Coords(x,y,phi));
            } else if (tagID == 177)// Tag 177
            {
                hmCyan.put("RS2In", new Coords(x,y,phi));
            } else if (tagID == 178)// Tag 178
            {
                hmCyan.put("RS2Out", new Coords(x,y,phi));
            } else if (tagID == 65)// Tag 65
            {
                hmCyan.put("BSIn", new Coords(x,y,phi));
            } else if (tagID == 66)// Tag 66
            {
                hmCyan.put("BSOut", new Coords(x,y,phi));
            } else if (tagID == 81)//Tag 81
            {
                hmCyan.put("DSIn", new Coords(x,y,phi));
            } else if (tagID == 82)//Tag 82
            {
                hmCyan.put("DSOut", new Coords(x,y,phi));
            } /**
             * Speichern von Maschine Magenta
             */
            else if (tagID == 97)// Tag 97
            {
                hmMagenta.put("CS1In", new Coords(x,y,phi));
            } else if (tagID == 98)// Tag 98
            {
                hmMagenta.put("CS1Out", new Coords(x,y,phi));
            } else if (tagID == 113)// Tag 113
            {
                hmMagenta.put("CS2In", new Coords(x,y,phi));
            } else if (tagID == 114)// Tag 114
            {
                hmMagenta.put("CS2Out", new Coords(x,y,phi));
            } else if (tagID == 129)// Tag 129
            {
                hmMagenta.put("RS1In", new Coords(x,y,phi));
            } else if (tagID == 130)// Tag 130
            {
                hmMagenta.put("RS1Out", new Coords(x,y,phi));
            } else if (tagID == 145)// Tag 145
            {
                hmMagenta.put("RS2In", new Coords(x,y,phi));
            } else if (tagID == 146)// Tag 146
            {
                hmMagenta.put("RS2Out", new Coords(x,y,phi));
            } else if (tagID == 161)// Tag 161
            {
                hmMagenta.put("BSIn", new Coords(x,y,phi));
            } else if (tagID == 162)// Tag 162
            {
                hmMagenta.put("BSOut", new Coords(x,y,phi));
            } else if (tagID == 49)//Tag 49
            {
                hmMagenta.put("DSIn", new Coords(x,y,phi));
            } else if (tagID == 50)//Tag 50
            {
                hmMagenta.put("DSOut", new Coords(x,y,phi));
            }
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
        m1.initCoordsMachine(1, 3984, 4324, 32);
        
        System.out.println(m1.hmCyan.toString());
        Coords c=m1.hmCyan.get("CS1In");
        System.out.println(c);
    }

}