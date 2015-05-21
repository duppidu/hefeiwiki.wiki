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
    private String Lampe;
    private Coord coord;
    private int id;

    // Map<String, Coord> hmCyan = new HashMap<>();
    // Map<String, Coord> hmMagenta = new HashMap<>();
    static Map<String, Machine> hmMachine = new HashMap<>();

    public Machine()
    {
    }

    public Machine(Coord coord, String Lampe, int id)
    {
        this.coord = coord;
        this.Lampe = Lampe;
        this.id = id;
    }

    public String getLampe()
    {
        return Lampe;
    }

    public Coord getCoord()
    {
        return coord;
    }

    public int getId()
    {
        return id;
    }

    /**
     * Wandelt die ID in den dazugehörigen Machinen Namen(String) um.
     *
     * @param id
     * @return
     */
    public static String idToName(int id)
    {

        if ((id == 1)||(id==97))
        {
            return "CS1In";
        } else if ((id == 2)||(id==98))
        {
            return "CS1Out";
        } else if ((id == 17)||(id==113))
        {
            return "CS2In";
        } else if ((id == 18)||(id==114))
        {
            return "CS2Out";
        } else if ((id == 33)||(id==129))
        {
            return "RS1In";
        } else if ((id == 34)||(id==130))
        {
            return "RS1Out";
        } else if ((id == 177)||(id==145))
        {
            return "RS2In";
        } else if ((id == 178)||(id==146))
        {
            return "RS2Out";
        } else if ((id == 65)||(id==161))
        {
            return "BSIn";
        } else if ((id == 66)||(id==162))
        {
            return "BSOut";
        } else if ((id == 81)||(id==49))
        {
            return "DSIn";
        }else if((id==82)||(id==50))
        {
        return "DSOut";
        }
        return null;
    }

    /**
     * füllen von Map mit erkannten Machinen
     * noch nicht fertig!
     */
    public void fill(int id)
    {
        String Name;
        Coord coord;
        String Collor=null;
        Name=idToName(id);//Wechseln von ID zu MaschinenName

        hmMachine.put(Name, (new Machine(new Coord(32,32,32), Collor, id)));//Test

    }
    /*
     public void initCoordMachine(int tagID, Coord coord)
     {

     switch (tagID)
     {
     /**
     * Speichern der Koordianten von Maschine Cyan
     */

    /*        case 1:
     hmCyan.put("CS1In", coord);
     break;
     case 2:
     hmCyan.put("CS1Out", coord);
     break;
     case 17:
     hmCyan.put("CS2In", coord);
     break;
     case 18:
     hmCyan.put("CS2Out", coord);
     break;
     case 33:
     hmCyan.put("RS1In", coord);
     break;
     case 34:
     hmCyan.put("RS1Out", coord);
     break;
     case 177:
     hmCyan.put("RS2In", coord);
     break;
     case 178:
     hmCyan.put("RS2Out", coord);
     break;
     case 65:
     hmCyan.put("BSIn", coord);
     break;
     case 66:
     hmCyan.put("BSOut", coord);
     break;
     case 81:
     hmCyan.put("DSIn", coord);
     break;
     case 82:
     hmCyan.put("DSOut", coord);
     break;
     */
    /**
     * Speichern von Maschine Magenta
     */
    /*       case 97:
     hmMagenta.put("CS1In", coord);
     break;
     case 98:
     hmMagenta.put("CS1Out", coord);
     break;
     case 133:
     hmMagenta.put("CS2In", coord);
     break;
     case 114:
     hmMagenta.put("CS2Out", coord);
     break;
     case 129:
     hmMagenta.put("RS1In", coord);
     break;
     case 130:
     hmMagenta.put("RS1Out", coord);
     break;
     case 145:
     hmMagenta.put("RS2In", coord);
     break;
     case 146:
     hmMagenta.put("RS2Out", coord);
     break;
     case 161:
     hmMagenta.put("BSIn", coord);
     break;
     case 162:
     hmMagenta.put("BSOut", coord);
     break;
     case 49:
     hmMagenta.put("DSIn", coord);
     break;
     case 50:
     hmMagenta.put("DSOut", coord);
     break;

     }

     }
     */
    public static void main(String[] args)
    {
        Machine m1 = new Machine();
       // m1.initCoordMachine(1, new Coord(23, 23, 22));

        /* System.out.println(m1.hmCyan.toString());
         Coord c=m1.hmCyan.get("CS1In");
         System.out.println(c);*/
        //  System.out.println(m1.hmCyan.get("CS1In"));
        m1.fill(1);

        System.out.println(m1.hmMachine.get("CS1In").coord);
        System.out.println(m1.hmMachine.get("CS1In").Lampe);
        System.out.println(m1.hmMachine.get("CS1In").id);

        System.out.println(idToName(130));

    }

}
