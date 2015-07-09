package main;

/**
 * alle Konfigurationsdaten, welche sich während eines Programmablaufs nie ändern
 * wird in Main Klasse geladen. Wird von Inhalt des XML-Files überschrieben.
 * @author alain
 */
public class Cfg
{
  public int roboNr=1;                  //Nr from 1 to 3
  public String teamColor="Magenta";    //Magenta / Cyan
  public String teamName="Solidus";     //
  public String mqttBrokerIp="localhost";
  public String robotIp="localhost";
  public String refBoxIp = "172.26.255.255";
  public String encKey = "randomkey";
  public String laserIp ="192.168.137.2";

}