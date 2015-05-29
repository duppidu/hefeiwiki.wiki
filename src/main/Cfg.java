package main;

/**
 * alle Konfigurationsdaten, welche sich während eines Programmablaufs nie ändern
 * wird in Main Klasse geladen.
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
  
  /*
  *MQTT
  */
    public String PathRefbox = "/robo/local/refbox/zones";
    public String PathInPos = "/robo/local/pos/inpos";
    public String PathNewTarget = "/robo/local/pos/target";
    public String PathTag = "/robo/local/cam/tag";
    public String PathColor = "/robo/local/cam/color";
    public String PathPosAct = "/robo/local/pos/actual";
    public String PathIpMqttLocal = "tcp://147.87.112.238:1883";
}