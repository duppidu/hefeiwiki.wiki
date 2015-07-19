package main;

/**
 * alle Konfigurationsdaten, welche sich während eines Programmablaufs nie
 * ändern wird in Main Klasse geladen. Wird von Inhalt des XML-Files
 * überschrieben.
 *
 * @author alain
 */
public class Cfg {

    public int roboNr = 1;                  //Nr from 1 to 3
    public String teamColor = "Cyan";    //Magenta / Cyan
    public String teamName = "Solidus";     //
    public String mqttBrokerIp = "localhost";
    public String robotIp = "localhost";
    public String refBoxIp = "172.20.255.255";
    public String encKey = "randomkey";
    public String laserIp = "192.168.137.2";
    public String ipMaster = "172.26.1.150";
    public String ipRobi1 = "172.26.1.151";
    public String ipRobi2 = "172.26.1.152";
    public String ipRobi3 = "172.26.1.153";

}
