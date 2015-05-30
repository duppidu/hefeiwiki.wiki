/*
 * Wen das Signal "Robo in Position" = true und das Tag erkannt wurde, wird die aktuelle Koordinate
 * in der Entschprechenden Map hinterlegt.
 */
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coord;
import cam.colorDetection.Lamps;

/**
 *
 * @author Felix Baertschi
 */
public class Machine
{

    private Coord coordIn;
    private Coord coordOut;
    private int id;
    private Lamps lamps;

    static Map<String, Machine> hmMachine = new HashMap<>();//Map mit unseren Maschinen

    public Machine()
    {
    }

    public Machine(Coord coordin,Coord coordOut, Lamps lamps, int id)
    {
        this.coordIn = coordin;
        this.coordOut = coordOut;
        this.id = id;
        this.lamps = lamps;
    }

    public Coord getCoordIn()
    {
        return coordIn;
    }
    public Coord getCoordOut()
    {
        return coordOut;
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

        if ((id == 1) || (id == 97))
        {
            return "CS1In";
        } else if ((id == 2) || (id == 98))
        {
            return "CS1Out";
        } else if ((id == 17) || (id == 113))
        {
            return "CS2In";
        } else if ((id == 18) || (id == 114))
        {
            return "CS2Out";
        } else if ((id == 33) || (id == 129))
        {
            return "RS1In";
        } else if ((id == 34) || (id == 130))
        {
            return "RS1Out";
        } else if ((id == 177) || (id == 145))
        {
            return "RS2In";
        } else if ((id == 178) || (id == 146))
        {
            return "RS2Out";
        } else if ((id == 65) || (id == 161))
        {
            return "BSIn";
        } else if ((id == 66) || (id == 162))
        {
            return "BSOut";
        } else if ((id == 81) || (id == 49))
        {
            return "DSIn";
        } else if ((id == 82) || (id == 50))
        {
            return "DSOut";
        }
        return null;
    }

    /**
     * füllen von Map mit erkannten Machinen Coord/Lampe/ID Key=MaschineName
     *
     * @param id
     * @param coord
     * @param lamps
     */
    public void fill(int id, Coord coordinp,Coord coordoutp, Lamps lamps)
    {
        String Name = idToName(id);//Wechseln von ID zu MaschinenName

        if (!hmMachine.containsKey(Name))//Testen ob MAschine vorhanden ist
        {
            hmMachine.put(Name, (new Machine(coordinp,coordoutp, lamps, id)));//neue Maschine erstellen
           
        } else
        {
            hmMachine.replace(Name, (new Machine(coordinp,coordoutp, lamps, id)));//ersetzen von alter Maschine
            
        }
    }

    @Override
    public String toString()
    {
        return "Machine{" + "coordIn=" + coordIn+", coordOut=" +coordOut+ ", id=" + id + ", lamps=" + lamps + '}';
    }

    public static void main(String[] args)
    {
        Machine m = new Machine();
        m.fill(1, new Coord(32, 32, 90),new Coord (5,3,2), new Lamps(false, false, false, true, true, true));
        System.out.println(hmMachine.get("CS1In").toString());

        //m.fill(1, new Coord(3442, 44, 90), new Lamps(true, true, false, false, true, true));
        //System.out.println(hmMachine.get("CS1In").toString());
    }

}
