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

    private Coord coord;
    private int id;
    private Lamps lamps;
    public int idToName;

    static Map<String, Machine> hmMachine = new HashMap<>();//Map mit unseren Maschinen

    public Machine()
    {
    }

    public Machine(Coord coord, Lamps lamps, int id)
    {
        this.coord = coord;
        this.id = id;
        this.lamps = lamps;
    }

    public Coord getCoord()
    {
        return coord;
    }

    public Lamps getLamps()
    {
        return lamps;
    }

    public static Map<String, Machine> getHmMachine()
    {
        return hmMachine;
    }

    public int getId()
    {
        return id;
    }

    /**
     * Wandelt die ID in den dazugehörigen Machinen Namen(String) um.
     *
     * @param idToName
     * @return
     */
    public static String idToName(int idToName)
    {
        String IdToName;
        switch (idToName)
        {

            case 1:
            case 97:
                IdToName = "CS1In";
                break;
            case 2:
            case 98:
                IdToName = "CS1Out";
                break;
            case 17:
            case 113:
                IdToName = "CS2In";
                break;
            case 18:
            case 114:
                IdToName = "CS2Out";
                break;
            case 33:
            case 129:
                IdToName = "RS1In";
                break;
            case 34:
            case 130:
                IdToName = "RS1Out";
                break;
            case 177:
            case 145:
                IdToName = "RS2In";
                break;
            case 178:
            case 146:
                IdToName = "RS2Out";
                break;
            case 65:
            case 161:
                IdToName = "BSIn";
                break;
            case 66:
            case 162:
                IdToName = "BSOut";
                break;
            case 81:
            case 49:
                IdToName = "DSIn";
                break;
            case 82:
            case 50:
                IdToName = "DSOut";
                break;
            default:
                IdToName = null;
                break;
        }
        return IdToName;
    }

    /**
     * füllen von Map mit erkannten Machinen Coord/Lampe/ID Key=MaschineName
     *
     * @param id
     * @param coord
     * @param lamps
     */
    public void fill(int id, Coord coord, Lamps lamps)
    {
        String Name = idToName(id);//Wechseln von ID zu MaschinenName

        if (!hmMachine.containsKey(Name))//Testen ob MAschine vorhanden ist
        {
            hmMachine.put(Name, (new Machine(coord, lamps, id)));//neue Maschine erstellen

        } else
        {
            hmMachine.replace(Name, (new Machine(coord, lamps, id)));//ersetzen von alter Maschine

        }
    }
/**
 * Generiert mit der front ID der Maschine  die zweite seite der Maschine
 * @param id
 * @param secondCoord
 * @return 
 */
    public Machine machineSecondSideGenerator(int id, Coord secondCoord)
    {
        Machine otherMachine;
        int secondId;
        Lamps defauldLamps = new Lamps(false, false, false, false, false, false);
        switch (id)
        {

            case 1:
                secondId = 2;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 17:
                secondId = 18;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 33:
                secondId = 34;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 177:
                secondId = 178;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 65:
                secondId = 66;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 81:
                secondId = 82;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 97:
                secondId = 98;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 113:
                secondId = 114;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 129:
                secondId = 130;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 145:
                secondId = 146;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 161:
                secondId = 162;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;
            case 49:
                secondId = 50;
                otherMachine = new Machine(secondCoord, defauldLamps, secondId);
                break;

            default:
                otherMachine = null;
                break;

        }
        return otherMachine;

    }

    @Override
    public String toString()
    {
        return "Machine{" + "coord=" + coord + ", id=" + id + ", lamps=" + lamps + '}';
    }

    public static void main(String[] args)
    {

        Machine m = new Machine();
        m.fill(1, new Coord(32, 32, 32), new Lamps(true, true, true, false, false, true));
        m.fill(17, new Coord(62, 62, 62), new Lamps(false, false, false, true, true, false));
        System.out.println(hmMachine.get("CS1In"));
        System.out.println(hmMachine.get("CS2In"));
    }

}
