package refBox;

import main.*;
import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.InvalidProtocolBufferException;
import comm.MqttCom;
import drive.Coord;
import fieldcommander.Mps;
import fieldcommander.Zones;
import java.awt.AWTException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.robocup_logistics.llsf_comm.ProtobufBroadcastPeer;
import org.robocup_logistics.llsf_comm.ProtobufMessage;
import org.robocup_logistics.llsf_comm.ProtobufMessageHandler;
import org.robocup_logistics.llsf_msgs.BeaconSignalProtos.BeaconSignal;
import org.robocup_logistics.llsf_msgs.ExplorationInfoProtos.ExplorationInfo;
import org.robocup_logistics.llsf_msgs.ExplorationInfoProtos.ExplorationZone;
import org.robocup_logistics.llsf_msgs.GameStateProtos.GameState;
import org.robocup_logistics.llsf_msgs.MachineInfoProtos.Machine;
import org.robocup_logistics.llsf_msgs.MachineInfoProtos.MachineInfo;
import org.robocup_logistics.llsf_msgs.MachineReportProtos.MachineReport;
import org.robocup_logistics.llsf_msgs.OrderInfoProtos.Order;
import org.robocup_logistics.llsf_msgs.OrderInfoProtos.OrderInfo;
import org.robocup_logistics.llsf_msgs.Pose2DProtos.Pose2D;
import org.robocup_logistics.llsf_msgs.RobotInfoProtos.RobotInfo;
import org.robocup_logistics.llsf_msgs.TeamProtos.Team;
import org.robocup_logistics.llsf_msgs.TimeProtos.Time;
import org.robocup_logistics.llsf_msgs.VersionProtos.VersionInfo;
import org.robocup_logistics.llsf_utils.NanoSecondsTimestampProvider;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.robocup_logistics.llsf_msgs.ExplorationInfoProtos.ExplorationSignal;
import org.robocup_logistics.llsf_msgs.MachineInfoProtos;
import org.robocup_logistics.llsf_msgs.MachineReportProtos;
import org.robocup_logistics.llsf_msgs.OrderInfoProtos;
import org.robocup_logistics.llsf_msgs.ZoneProtos.Zone;

/**
 * Die Klasse ComRefBox handelt die Kommunikation zur Schiedsrichterbox
 * (Refbox). Die Nachrichten von der Refbox werden empfangen und verarbeitet.
 * Das BeaconSignal, die entdeckten Maschinen (MPS) in der Explorationsphase und
 * die
 * erledigten Bestellungen werden an die Refbox geschickt. Der Spielzustand, die
 * Explorationsinfo, die Maschineninfo und die Bestellungen werden an den Broker
 * gesendet.
 *
 * @author Florian Gehrig
 * @version 2.0
 */
public class ComRefBox implements MqttCallback, Runnable
{

    // Logger deklarieren
    private static org.apache.log4j.Logger machineLog, mainLog;

    // Daten aus dem Config-File werden in Variablen gespeichert.
    private static final String TEAM_NAME = StartUp.cfg.teamName;
    private static final String ENCRYPTION_KEY = StartUp.cfg.encKey;
    private static final int JERSEY_NR = StartUp.cfg.roboNr;
    private static final String ROBOT_NAME = StartUp.cfg.teamName + StartUp.cfg.roboNr;
    private static final String HOST = StartUp.cfg.refBoxIp;

    // Variablen für die Kommunikation mit dem Broker.
    private MqttCom brokerLocal; //Broker der lokal auf dem Robotino läuft.
    private MqttCom brokerCentral; //Broker der zentral auf einem RaspberryPi läuft.
    private static final String BROKER_GAMEPHASE = "/robo/local/refbox/phase";
    private static final String BROKER_GAMESTATE = "/robo/local/refbox/state";
    private static final String BROKER_ZONES = "/robo/local/refbox/zones"; //Ist ein veraltetes Topic, da die Zonen neu zentral verarbeitet werden.
    private static final String BROKER_CENTRALZONES = "/field/refbox/zones";
    private static final String BROKER_MACHINE = "/robo/local/refbox/machines";
    private final String BROKERUSER = "ComRefBox" + JERSEY_NR;  //Brokerbenutzername mit Roboternummer.
    private boolean firstSendFlag = false; // Initflag, dass die Zonen nur einmal auf den Broker geschickt werden.

    // Verbindungen zur Refbox
    private static ProtobufBroadcastPeer peerPublic; //Zum Öffnen des öffentlichen Kanals.
    private static ProtobufBroadcastPeer peerPrivate; //Zum Öffnen des privaten verschlüssselten Kanals.

    private final static int PUBLIC_SENDPORT = 4445; //Port zum Senden auf dem öffentlichen Kanal.
    private final static int PUBLIC_RECVPORT = 4444; //Port zum Empfangen auf dem öffentlichen Kanal.

    private final static int CYAN_SENDPORT = 4446; //Port zum Senden auf dem privaten Kanal des blauen Teams.
    private final static int CYAN_RECVPORT = 4441; //Port zum Empfangen auf dem privaten Kanal des blauen Teams.

    private final static int MAGENTA_SENDPORT = 4447; //Port zum Senden auf dem privaten Kanal des roten Teams.
    private final static int MAGENTA_RECVPORT = 4442; //Port zum Empfangen auf dem privaten Kanal des roten Teams.

    private static final boolean local = false; //Bei einem false wird für das Senden und Empfangen der gleiche Port gesetzt.
    private static Team TEAM_COLOR; //Kommt von der Refbox in der GameState Nachricht.
    private static boolean cryptoInitFlag = false; //Flag für das Öffnen des privaten Kanals, sobald die Teamfarbe von der Refbox gesendet wird.
    private boolean sendBeacon = false; //Startflag für den Beaconthread in der run-Methode. Wird nach dem Aufbau des privaten Kanals in der Methode gameState gesetzt.

    // Listen von den Nachrichteninhalten
    private List<ExplorationZone> zoneList; //Liste mit den zwölf, dem Team zugeteilten, Zonen.
    private List<ExplorationSignal> signalList; //Liste mit den Lichtmustern für die einzelnen aufgestellten Maschinen (MPS).
    private List<Order> orderList; //Liste mit den Bestellungen.
    private List<Machine> machineList; //Liste mit den Maschinen (MPS) in der Produktionsphase.

    // Spielzustand
    private static GameState game; //Game Status aus der GameState Nachricht.
    private static String gamePhase; //Aktuelle Spielphase (PRE_GAME, SETUP, EXPLORATION, PRODUCTION, POST_GAME).
    private static String gameState; //Aktueller Spielstatus (WAIT_START, RUNNING, PAUSED).
    private String lastGamePhase; //Vorherige Spielphase.
    private String lastGameState; //Vorheriger Spielstatus.

    // Maschinen (MPS) melden in der Explophase.
    private Mps discovMachine; //Das Objekt MPS vom Broker.
    private Mps tempMachine; //Temporäre Variable, könnte wahrscheinlich entfernt werden. Ist momentan auskommentiert.
    private boolean callMethodSendMachines = false; //Flag um in der run-Methode die Methode sendMachines() aufzurufen.
    private boolean sendMachine = false; //Flag für das Senden des Maschinenreports.
    Map<String, String> lightPatternMap = new HashMap<>(); //Map mit dem Lichtmuster jeder Maschine (MPS).
    private MachineReportProtos.MachineReportEntry mi; //Eintrag für den Maschinenreport.
    private ProtobufMessage machineReport; //Nachricht für den Maschinenreport. Muss global deklariert werden, da sie in der run-Methode verwendet wird.

    /**
     * Im Konstruktor wird der Logger gesetzt, die Verbindung zum Broker
     * hergestellt und die Verbindung zum öffentlichen Kanal wird aufgebaut.
     * Es wird zudem ein Scheduler gestartet, mit dem die run-Methode alle
     * 2 Sekunden aufgerufen wird.
     */
    public ComRefBox()
    {
        // Logger setzen.
        ComRefBox.mainLog = LogFact.getMain(); //Hauptlogger
        ComRefBox.machineLog = LogFact.getMachine(); //Logger für die maschinenspezifischen Meldungen.
        // Verbindung zum Broker herstellen.
        comBroker();
        // Den öffentlichen Kanal aufbauen.
        setPeerPublic();
        // Scheduler für den Aufruf der run-Methode.
        StartUp.exSrv.scheduleAtFixedRate(this, 0, 2000, TimeUnit.MILLISECONDS);

    }

    /**
     * Stellt die Verbindung zum Broker her. Über das setCallback() wird ein
     * Topic als Feed abonniert. Bei jeder Änderung auf dem entsprechenden
     * Topic, wird die Methode messageArrived() aufgerufen.
     *
     * @see messageArrived()
     */
    private void comBroker()
    {
        brokerLocal = new MqttCom("tcp://" + StartUp.cfg.robotIp + ":1883", BROKERUSER); //Verbindung zum lokalen Broker.
        brokerCentral = new MqttCom("tcp://" + StartUp.cfg.mqttBrokerIp + ":1883", BROKERUSER); //Verbindung zum zentralen Broker.

        try
        {
            brokerCentral.setCallback(this, BROKER_MACHINE); //Es wird auf den Topic für die entdeckten Maschinen (MPS) gehört.
        }
        catch (MqttException ex)
        {
            mainLog.fatal("+++ComRefBox+++ Error while set the Callback to Broker. Message: " + ex);
        }
    }

    /**
     * Baut den öffentlichen Kanal zur Refbox auf. Der Kanal wird einem Handler
     * übergeben. Der Handler entscheidet dann, um welche Nachricht es sich
     * handelt.
     */
    private void setPeerPublic()
    {
        peerPublic = new ProtobufBroadcastPeer(HOST, local ? PUBLIC_SENDPORT : PUBLIC_RECVPORT, PUBLIC_RECVPORT);
        try
        {
            peerPublic.start();
        }
        catch (IOException e)
        {
            mainLog.fatal("Error while starting public peer. Message: " + e.getMessage());
        }

        peerPublic.<GameState>add_message(GameState.class);
        peerPublic.<ExplorationInfo>add_message(ExplorationInfo.class);
        peerPublic.<VersionInfo>add_message(VersionInfo.class);
        // Die Nachricht wurde bereits bei der letztjährigen Version registriert.
        // Laut dem Manual hat sie nichts mit den Robotern zu tun.
        // Evtl. ist sie nicht nötig und kann gelöscht werden, wurde aber nie getestet.
        peerPublic.<RobotInfo>add_message(RobotInfo.class);

        Handler handler = new Handler();
        peerPublic.register_handler(handler);
    }

    /**
     * Handelt die, von der Refbox, ankommenden Nachrichten. Für jede Nachricht
     * steht eine eigene Methode zur Verfügung. Zuerst wird entschieden, um
     * welche Nachricht es sich handelt, danach wird die entsprechende Methode
     * aufgerufen.
     */
    public class Handler implements ProtobufMessageHandler
    {
        /**
         * Handeln der ankommenden Nachrichten.
         * Die Funktion ist ähnlich zum Routing bei einem Router.
         *
         * @param in_msg
         * @param msg
         */
        @Override
        public void handle_message(ByteBuffer in_msg, GeneratedMessage msg)
        {
//            mainLog.info(msg.getDescriptorForType().getFullName()); // Schreibt die Namen der ankommenden Nachrichten in das Logfile.
            // Falls die Nachricht ein BeaconSignal ist, 
            // wird die Methode recvBeacon aufgerufen und der Nachrichtenbuffer mitgegeben.
            if (msg instanceof BeaconSignal)
            {
                recvBeacon(in_msg);
            }

            // ORDER INFO
            // Wird nur in der Produktionsphase an alle Roboter versendet.
            // Enthält alle eingegangene Bestellungen.
            else if (msg instanceof OrderInfo)
            {
                mainLog.debug("OrderInfo empfangen, juhee");
                recvOrder(in_msg);
            }
            // Diese Nachrichtenüberprüfung wurde zusätzlich zu Testzwecken eingesetzt,
            // da weder auf einer eigenen Refbox, noch auf der Refbox am Cup eine Order empfangen werden konnte.
            //else if (msg instanceof Order)
            //{
            //    mainLog.debug("Order empfangen");
            //    recvOrder(in_msg);
            //}

            // GAME STATE
            // Gibt die aktuelle Spielphase, den aktuellen Spielstatus, die Spielzeit und die Punkte.
            else if (msg instanceof GameState)
            {
                gameState(in_msg);
            }

            // EXPLORATION INFO
            // Wird nur in der Exploraitonsphase versendet. Jede Sekunde.
            else if (msg instanceof ExplorationInfo)
            {
                infoExploration(in_msg);
            }

            // MACHINE INFO
            // Wird an die Roboter nur in der Produktionsphase versendet.
            // Enthält den aktuellen Status und die Zonen der einzelnen Maschinen (MPS).
            else if (msg instanceof MachineInfo)
            {
                infoMachines(in_msg);
            }
        }

        /**
         * Wenn die Verbindung abbricht wird eine Infomeldung ins Log-File
         * geschrieben.
         *
         * @param e
         */
        @Override
        public void connection_lost(IOException e)
        {
            mainLog.info("Handler: Connection lost. Message: " + e.getMessage());
        }

        /**
         * Wenn die Verbindungszeit überschritten wird, wird eine Infomeldung
         * ins Log-File geschrieben.
         */
        @Override
        public void timeout()
        {
            mainLog.info("Handler: Timeout");
        }
    }

    /**
     * Der Roboter sendet alle 2 Sekunden ein Lebenszeichen an die Refbox. Wenn
     * das Signal bei der Refbox ankommt, erscheint Rechts auf der Seite bei der
     * Shell der Robotername mit der IP. Der Thread wird gestartet, sobald die
     * Teamfarbe in der GameState Nachricht gesetzt wurde.
     *
     * @see gameState(ByteBuffer in_msg)
     * @deprecated Das Senden der Beacons wird nun in der run-Methode
     * verarbeitet.
     */
    public class SendBeacon extends Thread
    {

        @Override
        public void run()
        {
            sendMachine = true;
            mainLog.debug("Beacon Thread started!");
            while (true)
            {
                try
                {
                    Thread.sleep(2000);
                }
                catch (InterruptedException e)
                {
                    mainLog.fatal("Error in BeaconThread while thread sleep.");
                }

                NanoSecondsTimestampProvider nstp = new NanoSecondsTimestampProvider();

                long ms = System.currentTimeMillis();
                long ns = nstp.currentNanoSecondsTimestamp();

                int sec = (int) (ms / 1000);
                long nsec = ns - (ms * 1000000L);

                Time t = Time.newBuilder().setSec(sec).setNsec(nsec).build();

                Pose2D pos = Pose2D.newBuilder().setX(0).setY(0).setOri(0).setTimestamp(t).build();

                BeaconSignal beaconSignal = BeaconSignal.newBuilder().
                        setTime(t).
                        setSeq(1).
                        setNumber(JERSEY_NR).
                        setPeerName(ROBOT_NAME).
                        setTeamName(TEAM_NAME).
                        setTeamColor(TEAM_COLOR).
                        setPose(pos).
                        build();
//                mainLog.debug("BeaconSignal from " + ROBOT_NAME + " is sended");
//                mainLog.debug("Ich bin Nr: " + beaconSignal.getNumber()
//                              + " Team: " + beaconSignal.getTeamName()
//                              + " Peer: " + beaconSignal.getPeerName()
//                              + " Live-Time: " + t.getSec()
//                              + "s. PosX: " + beaconSignal.getPose().getX()
//                              + " PosY: " + beaconSignal.getPose().getY()
//                              + " PosAngle:" + beaconSignal.getPose().getOri());

                ProtobufMessage msg = new ProtobufMessage(2000, 1, beaconSignal);
//                peerPublic.enqueue(msg); //zum Test falls privatePeer noch nicht existiert
                peerPrivate.enqueue(msg);
            }
        }
    }

    /**
     * Empfängt das Lebenszeichen der Refbox. Aus der Nachricht kann die
     * aktuelle Zeit, die Sequenznummer, die Roboternummer, der Teamname, der
     * Robotername, die Teamfarbe oder die aktuelle Position aufgerufen werden.
     *
     * @param in_msg
     */
    public void recvBeacon(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        BeaconSignal beaconSignal;
        Time t;
        try
        {
            beaconSignal = BeaconSignal.parseFrom(array);
            t = beaconSignal.getTime();

            mainLog.debug("Beaconsignal erhalten");
        }
        catch (InvalidProtocolBufferException e)
        {
            mainLog.fatal("Fault while parsing BeaconSignal. Message: " + e.getMessage());
        }
    }

    /**
     * Gibt die aktuelle Spielphase und den aktuellen Spielstatus als String
     * aus. Bei einer Änderung, wird die Phase und der Zustand auf den Broker
     * gesendet. Bei der ersten Nachricht wird die Teamfarbe gesetzt und der
     * verschlüsselte private Kanal wird aufgebaut. Der Kanal wird einem Handler
     * übergeben. Der Handler entscheidet dann, um welche Nachricht es sich
     * handelt.
     *
     * @param in_msg
     */
    public void gameState(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);

        try
        {
            game = GameState.parseFrom(array);

            gamePhase = game.getPhase().name(); //Die aktuelle Spielphase wird aus der Nachricht ausgelesen.
            gameState = game.getState().name(); //Der aktuelle Spielstatus wird aus der Nachricht ausgelesen.
            // Falls sich die Phase oder der Status ändert, werden beide aktuellen Zustände auf den Broker geschickt.
            if (!gamePhase.equals(lastGamePhase) | !gameState.equals(lastGameState))
            {
                brokerLocal.sendString(BROKER_GAMEPHASE, gamePhase);
                brokerLocal.sendString(BROKER_GAMESTATE, gameState);
                // Die Phase und der Zustand werden für die erneute Überprüfung als letze Phase und letzter Status gespeichert.
                lastGamePhase = gamePhase;
                lastGameState = gameState;
            }

//            mainLog.debug("Gamestate Name : " + gamePhase + " Gamestate State: " + gameState);
            // Es wird darauf gewartet, bis bei der Refbox die Farbe für das Team gesetzt wurde.
            if (!cryptoInitFlag) // Mit diesem Flag wird das Setzen der Teamfarbe nur einmal durchgeführt.
            {
                cryptoInitFlag = true;

                if (TEAM_NAME.equals(game.getTeamCyan()))
                {
                    TEAM_COLOR = Team.CYAN;
                }
                else if (TEAM_NAME.equals(game.getTeamMagenta()))
                {
                    TEAM_COLOR = Team.MAGENTA;
                }
                else
                {
                    mainLog.debug("No equal teamname in gamestate message. Name in cyan message:" + game.getTeamCyan() + "Name in Magenta message: " + game.getTeamMagenta());
                    cryptoInitFlag = false; // reset flag
                    return;
                }
                // Sobald die Teamfarbe gesetzt wurde, wird der private Peer mit den entsprechenden Ports aufgebaut.
                switch (TEAM_COLOR)
                {
                    case CYAN:
                        peerPrivate = new ProtobufBroadcastPeer(HOST, local ? CYAN_SENDPORT : CYAN_RECVPORT, CYAN_RECVPORT, true, 2, ENCRYPTION_KEY);
                        break;
                    case MAGENTA:
                        peerPrivate = new ProtobufBroadcastPeer(HOST, local ? MAGENTA_SENDPORT : MAGENTA_RECVPORT, MAGENTA_RECVPORT, true, 2, ENCRYPTION_KEY);
                        break;
                }

                if (peerPrivate != null)
                {
                    try
                    {
                        peerPrivate.start();
                    }
                    catch (IOException e)
                    {
                        mainLog.fatal("Exception while start private peer. Message: " + e.getMessage());
                    }

                    // Die Nachrichten werden registriert.
                    peerPrivate.<BeaconSignal>add_message(BeaconSignal.class);
                    peerPrivate.<OrderInfo>add_message(OrderInfo.class);
                    peerPrivate.<MachineInfo>add_message(MachineInfo.class);
                    peerPrivate.<MachineReport>add_message(MachineReport.class);

                    // Ein neuer Handler wird erstellt und die Nachrichten übergeben.
                    Handler handler = new Handler();
                    peerPrivate.register_handler(handler);

                    // Sobald der Peer aufgebaut ist, wird in der run-Methode das Senden des Beaconsignals aktiviert.
                    sendBeacon = true;
                    // Nach altem Stand wurde aus der inneren Klasse ein neuer Thread erzeugt.
                    //SendBeacon beaconThread = new SendBeacon();
                    //beaconThread.setName("ComRefBox_Beacon_Thread");
                    //beaconThread.start();
                }
            }
        }
        catch (InvalidProtocolBufferException | MqttException e)
        {
            mainLog.fatal("Error while parsing game state or not send to the Broker. Message: " + e.getMessage());
        }
    }

    /**
     * Handelt die Zonen und das Lichtsignalmuster in der Explophase. Die Zonen
     * des eigenen Teams werden aus der Liste in ein Array gelesen. Das Array
     * wird zu einem String geparst und über den Broker an den ExploController
     * gesendet. Das Lichtsignalmuster wird in einer HashMap gespeichert. Das
     * Muster ist dabei der Schlüssel und der TypeString der Wert. Mit dem
     * erkannten Lichtmuster kann der entsprechende TypeString aus der HashMap
     * gelesen
     * und an die Refbox gesendet werden.
     *
     * @see sendMachines(Mps discovMachine)
     * @param in_msg
     */
    public void infoExploration(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        ExplorationInfo info;

//        mainLog.debug("Exploration info received:");
        try
        {
            info = ExplorationInfo.parseFrom(array);

            zoneList = info.getZonesList(); //Die Liste mit Zonen in der Nachricht wird in eine eigene Liste gepackt.
            int[] zarray = new int[12]; //Ein Array von zwölf Plätzen wird generiert.
            // In der Liste stehen jeweils alle Zonen beider Teams.
            // Für jede Zone steht auch die dazugehörige Teamfarbe.
            // Die Reihenfolge ist sortiert und fängt mit CYAN an.
            switch (TEAM_COLOR.name())
            {
                // Falls die Teamfarbe CYAN ist, werden die ersten zwölf Zeilen (0-11)
                // aus der Liste ausgelesen und in das Array gespeichert.
                case "CYAN":
                    for (int i = 0; i < 12; i++)
                    {
                        zarray[i] = zoneList.get(i).getZone().getNumber();
                    }
                    break;
                // Falls die Teamfarbe MAGENTA ist, werden die Zeilen 12-23 
                // aus der Liste ausgelesen und in das gleiche Array gespeichert.
                case "MAGENTA":
                    for (int i = 0; i < 12; i++)
                    {
                        zarray[i] = zoneList.get(i + 12).getZone().getNumber();
                    }
                    break;
                default:
                    mainLog.debug("No Teamname to set the Zones in Explo.");
                    break;
            }
            // Danach wird versucht die Zonen als String in der Form "-Z1-Z2-Z3" einmalig auf den Broker zu senden.
            try
            {
                if (!firstSendFlag)
                {
                    firstSendFlag = true;
                    brokerCentral.sendString(BROKER_CENTRALZONES, "-Z" + zarray[0]
                                                                  + "-Z" + zarray[1]
                                                                  + "-Z" + zarray[2]
                                                                  + "-Z" + zarray[3]
                                                                  + "-Z" + zarray[4]
                                                                  + "-Z" + zarray[5]
                                                                  + "-Z" + zarray[6]
                                                                  + "-Z" + zarray[7]
                                                                  + "-Z" + zarray[8]
                                                                  + "-Z" + zarray[9]
                                                                  + "-Z" + zarray[10]
                                                                  + "-Z" + zarray[11]);
                }
//                    mainLog.debug("Zone sended to Broker");
            }
            catch (MqttException ex)
            {
                mainLog.error("Error while send the zones to Broker: " + ex.getMessage());
            }

//            mainLog.debug("-Z" + zarray[0]
//                          + "-Z" + zarray[1]
//                          + "-Z" + zarray[2]
//                          + "-Z" + zarray[3]
//                          + "-Z" + zarray[4]
//                          + "-Z" + zarray[5]
//                          + "-Z" + zarray[6]
//                          + "-Z" + zarray[7]
//                          + "-Z" + zarray[8]
//                          + "-Z" + zarray[9]
//                          + "-Z" + zarray[10]
//                          + "-Z" + zarray[11]);
            signalList = info.getSignalsList(); // Die Liste mit den Lichtmustern wird aus der Nachricht in eine eigene Liste gespeichert.

            //  Für jeden TypeString werden die Lampenzustände in einen String verpackt, mit der Form "000", "RedOrangeGreen".
            for (int i = 0; i < 6; i++)
            {
                ExplorationSignal m0 = signalList.get(i);
                String lightPatternString = "" + m0.getLights(0).getState().getNumber() //String Lampenmuster "011".
                                            + m0.getLights(1).getState().getNumber()
                                            + m0.getLights(2).getState().getNumber();
                lightPatternMap.put(lightPatternString, m0.getType()); //Eintrag in die Map; "011", "kFd$a6xb".
            }
//            mainLog.debug("Lichtmuster: " + lightPatternMap.toString());
        }
        catch (InvalidProtocolBufferException ex)
        {
            mainLog.fatal("Error while parsing explo signal. Message: " + ex);
        }
    }

    /**
     * Es werden die Informationen über die Maschinen (MPS) in der
     * Produktionsphase
     * verarbeitet.
     * Diese Methode wurde noch nicht ausprogrammiert und steht noch so vom
     * vorigen Jahr.
     *
     * @param in_msg
     */
    public void infoMachines(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        try
        {
            MachineInfo mInfo;
            mInfo = MachineInfoProtos.MachineInfo.parseFrom(array);
            machineList = mInfo.getMachinesList();
//            machineLog.debug("MACHINE INFOS recived!");
            for (Machine machine : machineList)
            {
//                machineLog.debug("Name: " + machine.getName() + "-> Type: " + machine.getType() + "-> Status:" + machine.getState() + "-> Zone:" + machine.getZone());
            }
        }
        catch (InvalidProtocolBufferException ex)
        {
            mainLog.fatal("Error while parsing machine info. Message: " + ex);
        }
    }

    /**
     * Die geforderten Bestellungen werden durch die Refbox versendet.
     * Diese Methode wurde noch nicht ausprogrammiert und steht noch so vom
     * vorigen Jahr.
     *
     * @param in_msg
     */
    public void recvOrder(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        OrderInfo info;

        try
        {
//            info = OrderInfo.parseFrom(array);
            info = OrderInfoProtos.OrderInfo.parseFrom(array);
            // Wurde zu Testzwecken eingesetzt, da in keiner Weise jemals Bestellungen von der Refbox empfangen werden konnten.
            //OrderInfoProtos.Order.parseFrom(array); 

            mainLog.debug("Order info received:");
            orderList = info.getOrdersList();
            int i = 0;
            for (Order o : orderList)
            {
                mainLog.debug("Order " + i + ":" + o);
                ++i;
            }
        }
        catch (InvalidProtocolBufferException ex)
        {
            mainLog.error("Error while parsing order info. Message: " + ex);
        }
    }

    /**
     * Die erledigten Bestellungen werden an die Refbox gesendet.
     * Diese Methode wurde noch nicht programmiert,
     * da es Probleme mit dem Empfang der Nachrichten in der Produktionsphase
     * gab.
     */
    public void sendDoneJobs()
    {

    }

    /**
     * Die in der Explophase entdeckten Maschinen (MPS) werden der Refbox
     * gemeldet.
     * Vom Objekt Mps kommen die ID, die Koordinaten und das Lampenmuster. Mit
     * der Methode fieldcommander.Mps.idToNameRefbox() wird die ID in einen
     * Namen
     * umgewandelt. Mit der Methode fieldcommander.Zones.zoneDetector() werden
     * die
     * Koordinaten in die entsprechende Zone umgewandelt. Mit der Methode
     * fieldcommander.Mps.getLamps wird das Lampenmuster als Boolean geholt und
     * in ein String mit der Form "000" umgewandelt.
     * Erst wenn alle drei Informationen vorhanden sind, wird ein neuer
     * Maschinenreporteintrag generiert.
     *
     * @see fieldcommander.Mps.idToNameRefbox()
     * @see fieldcommander.Zones.zoneDetector()
     * @see fieldcommander.Mps.getLamps()
     * @see cam.Lamps
     * @param discovMachine
     */
    public void sendMachines(Mps discovMachine)
    {
        boolean machineZoneNull = false;
        boolean machineNameNull = false;
        boolean machineTypeNull = false;
        double x;
        double y;
        // Die ID kommt aus dem vom Broker gesendeten Objekt.
        String machineName = discovMachine.idToNameRefbox(discovMachine.getId());

        // Das Objekt Mps über den Broker enthält die Anfahrtskoordinaten für den Roboter.
        // Diese Koordinaten stehen einen halben Meter von der Maschine (MPS) entfernt.
        // Deshalb müssen die Koordinaten mit Trigonometrie umgerechnet werden, 
        // um die Koordinaten der Maschine (MPS) zu erhalten.
        Zones z = new Zones();
        x = discovMachine.getCoord().getX() + 1 * Math.cos(Math.toRadians(discovMachine.getCoord().getPhi()));
        y = discovMachine.getCoord().getY() + 1 * Math.sin(Math.toRadians(discovMachine.getCoord().getPhi()));
        Coord coordOfMps = new Coord(x, y, 1);
        // Mit der Methode fieldcommander.Zones.zoneDetector() kann die Zone herausgefunden werden. 
        String zoneString = z.zoneDetector(coordOfMps);
        // Mit einem Case wird die Zone als String in eine Zone umgewandelt.
        Zone machineZone;
        switch (zoneString)
        {
            case "Z1":
                machineZone = Zone.Z1;
                break;
            case "Z2":
                machineZone = Zone.Z2;
                break;
            case "Z3":
                machineZone = Zone.Z3;
                break;
            case "Z4":
                machineZone = Zone.Z4;
                break;
            case "Z5":
                machineZone = Zone.Z5;
                break;
            case "Z6":
                machineZone = Zone.Z6;
                break;
            case "Z7":
                machineZone = Zone.Z7;
                break;
            case "Z8":
                machineZone = Zone.Z8;
                break;
            case "Z9":
                machineZone = Zone.Z9;
                break;
            case "Z10":
                machineZone = Zone.Z10;
                break;
            case "Z11":
                machineZone = Zone.Z11;
                break;
            case "Z12":
                machineZone = Zone.Z12;
                break;
            case "Z13":
                machineZone = Zone.Z13;
                break;
            case "Z14":
                machineZone = Zone.Z14;
                break;
            case "Z15":
                machineZone = Zone.Z15;
                break;
            case "Z16":
                machineZone = Zone.Z16;
                break;
            case "Z17":
                machineZone = Zone.Z17;
                break;
            case "Z18":
                machineZone = Zone.Z18;
                break;
            case "Z19":
                machineZone = Zone.Z19;
                break;
            case "Z20":
                machineZone = Zone.Z20;
                break;
            case "Z21":
                machineZone = Zone.Z21;
                break;
            case "Z22":
                machineZone = Zone.Z22;
                break;
            case "Z23":
                machineZone = Zone.Z23;
                break;
            case "Z24":
                machineZone = Zone.Z24;
                break;
            default:
                machineZoneNull = true;
                machineZone = null;
                mainLog.debug("Error in the Zone Case, the default Case set the Zone to 1");
                break;
        }

        // Das Objekt Mps über den Broker sendet das Lichtmuster der Maschine (MPS).
        // Mit einer verkürzten Ifelse-Abfrage wird der Boolean in ein Int geparst.
        int lampRed = (discovMachine.getLamps().isRedOn() ? 1 : 0);
        int lampOrange = (discovMachine.getLamps().isOrangeOn() ? 1 : 0);
        int lampGreen = (discovMachine.getLamps().isGreenOn() ? 1 : 0);
        String lamps = ("" + lampRed + lampOrange + lampGreen); //Die Integer werden in einen String gepackt.
        String typeString = lightPatternMap.get(lamps); //Mit dem String kann der entsprechende TypeString aus der Map gelesen werden.

        // Erst wenn alle drei Informationen vorhanden sind, wird der Maschinenreporteintrag erstellt.
        if (typeString == null)
        {
            machineTypeNull = true;
        }
        if (machineName == null)
        {
            machineNameNull = true;
        }
        if (machineZone == null)
        {
            machineZoneNull = true;
        }

        if (!machineTypeNull && !machineNameNull && !machineZoneNull)
        {
            // Aus dem Namen, dem TypeString und der Zone wird ein neuer Maschinenreporteintrag generiert.
            mi = MachineReportProtos.MachineReportEntry
                    .newBuilder()
                    .setName(machineName)
                    .setType(typeString)
                    .setZone(machineZone)
                    .build();
            // Der Maschinenreporteintrag wird mit der Teamfarbe einem Maschinenreport hinzugefügt.
            MachineReport mr = MachineReport.newBuilder().addMachines(mi).setTeamColor(TEAM_COLOR).build();
            // Es wird eine neue Nachricht mit dem Maschinenreport erstellt.
            machineReport = new ProtobufMessage(2000, 61, mr);
            // In der run-Methode wird die Nachricht dem Peer zum Senden übergeben. 
            // Mit der Variable wird das Senden in der run-Methode aktiviert.
            sendMachine = true;
        }
        machineLog.debug("Send machine to refbox. Name: " + machineName + "Type: " + typeString + "Zone: " + machineZone);
    }

    /**
     * Erzwungene Methode von org.eclipse.paho.client.mqttv3.MqttCallback. Es
     * wird eine Meldung ins Log-File geschrieben.
     *
     * @param thrwbl
     */
    @Override
    public void connectionLost(Throwable thrwbl)
    {
        mainLog.info("Broker ComRefBox: Connection lost");
    }

    /**
     * Ankommende Nachrichten vom Broker werden ausgewertet. Erzwungene Methode
     * von org.eclipse.paho.client.mqttv3.MqttCallback. In der Nachricht wird
     * der Topic und die Message geschickt.
     *
     * @param topic
     * @param message
     * @throws Exception
     */
    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        if (topic.equals(BROKER_MACHINE))
        {
            mainLog.debug("Message Machine is arrived on ComRefBox!");
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            discovMachine = (Mps) d; //Das ankommende Objekt wird in einer Variable gespeichert.
            callMethodSendMachines = true; //In der run-Methode wird die Methode sendMachines() aufgerufen.

            // Die Variable tempMachine und die if-Abfrage werden mittlerweile nicht mehr benötigt.
            // Der Code wurde bereits auskommentiert ist aber noch nicht getestet.
            // Detaillierte Informationen dazu stehen im Wiki.
            //tempMachine = (Mps) d;
            //int id = tempMachine.getId();
            //if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50 || id == 49 || id == 81)
            //{
            //    discovMachine = (Mps) d; //Das ankommende Objekt wird in einer Variable gespeichert.
            //    callMethodSendMachines = true; //In der run-Methode wird die Methode sendMachines() aufgerufen.
            //}
        }
    }

    /**
     * Erzwungene Methode von org.eclipse.paho.client.mqttv3.MqttCallback.
     *
     * @param imdt
     */
    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
//        mainLog.info("Broker ComRefBox: delivered");
    }

    /**
     * Erzwungene Methode vom Interface Runnable.
     * Das Beaconsignal wird aufbereitet und gesendet, sobald der private Peer
     * aufgebaut ist.
     * Sobald ein neues Objekt Mps auf dem Broker ankommt wird die Methode
     * sendMachines() aufgerufen.
     * In der Explorationsphase wird die Nachricht Maschinenreport über den
     * privaten Peer gesendet.
     * Die Methode wird vom Scheduler im Konstruktor alle 2 Sekunden aufgerufen.
     */
    @Override
    public void run()
    {
        // Senden des Beaconsignals.
        if (sendBeacon)
        {
            NanoSecondsTimestampProvider nstp = new NanoSecondsTimestampProvider();

            long ms = System.currentTimeMillis(); //Zeitstempel in Millisekunden.
            long ns = nstp.currentNanoSecondsTimestamp(); //Zeitstempel in Nanosekunden.

            int sec = (int) (ms / 1000); //Zeitstempel in Sekunden umrechnen.
            long nsec = ns - (ms * 1000000L); //Die angebrochene Sekunde in Nanosekunden angeben.

            Time t = Time.newBuilder().setSec(sec).setNsec(nsec).build(); //Zeit wird zusammengesetzt zu Sekunden und Nanosekunden.

            // Für die Visualisierung kann die Position des Roboters mitgegeben werden.
            // Da die Zeit fehlte und am Cup immer noch keine Visualisierung vorhanden ist, wurde darauf verzichtet.
            // Die Position muss jedoch in jedem Fall der Nachricht mitgegebn werden, deshalb den Wert 0.
            Pose2D pos = Pose2D.newBuilder().setX(0).setY(0).setOri(0).setTimestamp(t).build(); //Aus den Koordinaten des Roboters wird eine Position gebildet.

            // Das Beaconsignal wird mit dem Zeitstempel, der Sequenznummer, der Roboternummer, 
            // dem Roboternamen, dem Teamnamen, der Teamfarbe und der Position aufgebaut.
            BeaconSignal beaconSignal = BeaconSignal.newBuilder().
                    setTime(t).
                    setSeq(1).
                    setNumber(JERSEY_NR).
                    setPeerName(ROBOT_NAME).
                    setTeamName(TEAM_NAME).
                    setTeamColor(TEAM_COLOR).
                    setPose(pos).
                    build();
            ProtobufMessage msg = new ProtobufMessage(2000, 1, beaconSignal); // Eine neue Nachricht mit den Informationen wird erzeugt. 

            //peerPublic.enqueue(msg); //Zum Test falls privater Peer noch nicht existiert.
            peerPrivate.enqueue(msg); //Die Nachricht wird über den privaten Peer gesendet.
        }

        // Aufruf der Methode sendMachines()
        if (callMethodSendMachines)
        {
            sendMachines(discovMachine);
            callMethodSendMachines = false;
        }

        // Senden des Maschinenreports über den privaten Kanal.
        if (sendMachine && gamePhase.equals("EXPLORATION"))
        {
            try
            {
                Thread.sleep(500);
                peerPrivate.enqueue(machineReport); //Die Nachricht wird über den privaten Peer gesendet.
                Thread.sleep(500);
                System.out.println("Machinereport send");
            }
            catch (InterruptedException ex)
            {
                mainLog.error("Machine report send Error", ex);
            }
        }
    }

    public static void main(String[] args) throws AWTException
    {
        ComRefBox r1 = new ComRefBox();
    }
}
