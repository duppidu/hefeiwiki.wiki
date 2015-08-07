/**
 * Zuständig für das Speichern und Verwaltet neuer Maschinen. Weist den
 * erkannten ID`s den richtigen Maschinen Name zu. Sind alle Daten gesammelt und
 * im ExploControll gesichert, werden die Daten in der entschprechenden Map
 * hinterlegt.
 *
 */
package fieldcommander;

import java.util.HashMap;
import java.util.Map;
import drive.Coord;
import cam.Lamps;
import java.io.Serializable;

/**
 * Some Text
 *
 * @author Felix Baertschi, Lukas Hofmann
 */
public class Mps implements Serializable {

    private Coord coord;
    private int id;
    private Lamps lamps;
    private int idToName;

    static Map<String, Mps> hmMachine = new HashMap<>();//Map mit unseren Maschinen

    /**
     *
     * Default Konstruktor
     */
    public Mps() {

    }

    /**
     * Konstruktor mit Übergabewerten zum Speichern einer Maschine. Je Tag einer
     * MPS, wird eine Maschnine erstellt und mit den entsprecchenden Werten
     * gespeichert. INPUT: Coordinaten , Lampen je nach leuchten auf true und
     * die Id des Tags OUTPUT: Coordinaten, Lampen alle auf false und die Id des
     * Tags
     *
     * @param coord -Coordinaten der Maschine (In oder Out)
     * @param lamps -Objekt Lampen der Maschie
     * @param id -Input oder Outputag der Maschine
     * @see Lamps
     * @see Coord
     */
    public Mps(Coord coord, Lamps lamps, int id) {
        this.coord = coord;
        this.id = id;
        this.lamps = lamps;
    }

    /**
     * getCoord
     *
     * @return coord -gibt die Koordianten des gespeicherten Maschinenteils
     * Zurück
     * @see Coord
     */
    public Coord getCoord() {
        return coord;
    }

    /**
     * getLamps
     *
     * @return lamps -gibt die erkannte Lampensignatur des Maschinenteils
     * zurück.
     * @see Lamps
     */
    public Lamps getLamps() {
        return lamps;
    }

    /**
     * getHmMachine gibt die Hash map mit allen gespeicherten Maschinen zurück.
     *
     * @return hmMachine
     */
    public static Map<String, Mps> getHmMachine() {
        return hmMachine;
    }

    /**
     * getId gibt die ID der gespeicherten Maschine zurück.
     *
     * @return id
     */
    public int getId() {
        return id;
    }

    /**
     * Wandelt die ID, in den dazugehörigen Maschinen Namen(String) um.
     *
     * @param idToName -erkanntes Tag
     * @return IdToName -String mit dem Namen der Maschine
     */
    public static String idToName(int idToName) {
        String IdToName;
        switch (idToName) {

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
                IdToName = "DSOut";
                break;
            case 82:
            case 50:
                IdToName = "DSIn";
                break;
            default:
                IdToName = null;
                break;
        }
        return IdToName;
    }

    public String idToNameRefbox(int idToName) {
        String IdToName;
        switch (idToName) {
            case 1:
            case 2:
                IdToName = "C-CS1";
                break;
            case 17:
            case 18:
                IdToName = "C-CS2";
                break;
            case 33:
            case 34:
                IdToName = "C-RS1";
                break;
            case 177:
            case 178:
                IdToName = "C-RS2";
                break;
            case 65:
            case 66:
                IdToName = "C-BS";
                break;
            case 81:
            case 82:
                IdToName = "C-DS";
                break;

            case 97:
            case 98:
                IdToName = "M-CS1";
                break;
            case 113:
            case 114:
                IdToName = "M-CS2";
                break;
            case 129:
            case 130:
                IdToName = "M-RS1";
                break;
            case 145:
            case 146:
                IdToName = "M-RS2";
                break;
            case 161:
            case 162:
                IdToName = "M-BS";
                break;
            case 49:
            case 50:
                IdToName = "M-DS";
                break;
            default:
                IdToName = null;
                break;
        }
        return IdToName;
    }

    /**
     * Füllen der Map mit den erkannten Maschinen Coord/Lampe/ID
     * Key=MaschineName. Beim Speichern einer bereits vorhandenen Maschine wird
     * die alte Maschine überschriben.
     *
     * @param machine -Speichert eine Maschine in der Hash Map
     */
    public void fill(Mps machine) {
        String Name = idToName(machine.getId());//Wechseln von ID zu MaschinenName

        if (!hmMachine.containsKey(Name))//Testen ob MAschine vorhanden ist
        {
            hmMachine.put(Name, (machine));//neue Maschine erstellen
            // System.out.println("Fill: " + Name + " " + machine);

        } else {
            hmMachine.replace(Name, (machine));//ersetzen von alter Maschine

        }
    }

    /**
     * Generiert mit der front ID der Maschine die zweite Seite der Maschine.
     *
     * @param id -Input Tag der Maschine
     * @param secondCoord -Coords auf der Ausgangsseite
     * @return otherMachine -Gibt eine Maschine mit allen Lampen auf false
     * zurück
     * @deprecated 
     */
    public Mps machineSecondSideGenerator(int id, Coord secondCoord) {
        Mps otherMachine;
        int secondId;
        Lamps defauldLamps = new Lamps(false, false, false, false, false, false);
        switch (id) {
            case 1:
                secondId = 2;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 17:
                secondId = 18;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 33:
                secondId = 34;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 177:
                secondId = 178;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 65:
                secondId = 66;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 81:
                secondId = 82;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 97:
                secondId = 98;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 113:
                secondId = 114;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 129:
                secondId = 130;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 145:
                secondId = 146;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 161:
                secondId = 162;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            case 49:
                secondId = 50;
                otherMachine = new Mps(secondCoord, defauldLamps, secondId);
                break;
            default:
                otherMachine = null;
                break;
        }
        return otherMachine;
    }

    /**
     *
     * Testet ob die ID zu der Seite von Cyan gehört. Wen JA, dann true. Wen
     * NEIN, dann false.
     *
     * @param id
     * @return
     */
    public boolean ifCyan(int id) {
        boolean anwesend;
        switch (id) {
            case 1:
            case 2:
                anwesend = true;
                break;
            case 17:
            case 18:
                anwesend = true;
                break;
            case 33:
            case 34:
                anwesend = true;
                break;
            case 177:
            case 178:
                anwesend = true;
                break;
            case 65:
            case 66:
                anwesend = true;
                break;
            case 81:
            case 82:
                anwesend = true;
                break;
            default:
                anwesend = false;
                break;
        }
        return anwesend;
    }

    @Override
    public String toString() {
        return "Machine{" + "coord=" + coord + ", id=" + id + ", lamps=" + lamps + '}';
    }

    public static void main(String[] args) {

        Mps m = new Mps();
        //m.fill(1, new Coord(32, 32, 32), new Lamps(true, true, true, false, false, true));
        //m.fill(17, new Coord(62, 62, 62), new Lamps(false, false, false, true, true, false));
        //System.out.println(hmMachine.get("CS1In"));
        //System.out.println(hmMachine.get("CS2In"));
    }

}
