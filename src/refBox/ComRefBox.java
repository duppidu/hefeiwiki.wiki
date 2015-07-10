package refBox;

import com.google.protobuf.GeneratedMessage;
import com.google.protobuf.InvalidProtocolBufferException;
import comm.MqttCom;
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
import java.util.logging.Level;
import java.util.logging.Logger;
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
import main.*;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.robocup_logistics.llsf_msgs.ExplorationInfoProtos.ExplorationSignal;
import org.robocup_logistics.llsf_msgs.MachineInfoProtos;
import org.robocup_logistics.llsf_msgs.MachineReportProtos.MachineReportEntry;
import org.robocup_logistics.llsf_msgs.ZoneProtos.Zone;

/**
 *
 * @author Florian Gehrig
 */
public class ComRefBox implements MqttCallback, Runnable
{
    // Logger deklarieren
    private static org.apache.log4j.Logger machineLog, mainLog;

    // 
    private static final String TEAM_NAME = Main.cfg.teamName;
    private static final String ENCRYPTION_KEY = Main.cfg.encKey;
    private static final int JERSEY_NR = Main.cfg.roboNr;
    private static final String ROBOT_NAME = Main.cfg.teamName + Main.cfg.roboNr;
    private static final String HOST = Main.cfg.refBoxIp;

    private MqttCom brokerLocal;
    private MqttCom brokerCentral;
    private static final String BROKERGAMEPHASE = "/robo/local/refbox/phase";
    private static final String BROKERGAMESTATE = "/robo/local/refbox/state";
    private static final String BROKERZONES = "/robo/local/refbox/zones";
    private static final String BROKERCENTRALZONES = "/field/refbox/zones";
    private static final String BROKERMACHINE = "/field/complete/machine";
    private static final String BROKERUSER = "ComRefBox";

    /**
     * Recived from refbox (game state message)
     */
    private static Team TEAM_COLOR;

    private static final boolean local = false;// if refbox is on same machine

    private final static int PUBLIC_SENDPORT = 4445;
    private final static int PUBLIC_RECVPORT = 4444;

    private final static int CYAN_SENDPORT = 4446;
    private final static int CYAN_RECVPORT = 4441;

    private final static int MAGENTA_SENDPORT = 4447;
    private final static int MAGENTA_RECVPORT = 4442;

    // CONNECTION
    private static ProtobufBroadcastPeer peerPublic;   //open public channel for all
    private static ProtobufBroadcastPeer peerPrivate;  //private encrypted channel for team

    /**
     * Flag for open the private peer when the refbox send the
     */
    private static boolean cryptoInitFlag = false;

    // Lists from Communication
    public static List<Order> orderList;
    public static List<Machine> mList;

    // GameStates
    public static GameState game;              // Game Status
    public static String gamePhase;            // Aktuelle Game Phase (PRE_GAME, EXPLORATION, PRODUCTION, POST_GAME)
    public static String gameState;            // Aktueller Game Status (WAIT_START, RUNNING, PAUSED)

    Map<String, String> lightPatternMap = new HashMap<>();
    private Mps discovMachine;

    public ComRefBox()
    {
        // Set Logger
        ComRefBox.mainLog = LogFact.getMain();// Root Logger
        ComRefBox.machineLog = LogFact.getMachine();
        
        comBroker();
        
        setPeerPublic();
    }
    
    private void comBroker()
    {
        brokerLocal = new MqttCom("tcp://" + Main.cfg.robotIp + ":1883", BROKERUSER);
        brokerCentral = new MqttCom("tcp://" + Main.cfg.mqttBrokerIp + ":1883", BROKERUSER);

        try
        {
            brokerCentral.setCallback(this, BROKERMACHINE);
        }
        catch (MqttException ex)
        {
            Logger.getLogger(ComRefBox.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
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
        peerPublic.<RobotInfo>add_message(RobotInfo.class);

        Handler handler = new Handler();
        peerPublic.register_handler(handler);
    }

    public class Handler implements ProtobufMessageHandler
    {
        @Override
        public void handle_message(ByteBuffer in_msg, GeneratedMessage msg)
        {
//            mainLog.debug(msg.getDescriptorForType().getFullName()); // Schreibt die Namen der ankommenden Nachrichten in das Logfile.
            // Falls die Nachricht ein BeaconSignal ist, 
            // wird die Methode recvBeacon aufgerufen und der Nachrichtenbuffer mitgegeben.
            if (msg instanceof BeaconSignal)
            {
                recvBeacon(in_msg);
            }

            // ORDER INFO
            else if (msg instanceof OrderInfo)
            {
                mainLog.debug("Order empfangen, juhee");
                recvOrder(in_msg);
            }

            // GAME STATE
            // Gibt die Aktuelle Spielphase, Spielstatus, Spielzeit, die Punkte und ob noch Zeit vorhanden ist.
            else if (msg instanceof GameState)
            {
                gameState(in_msg);
            }

            // EXPLORATION INFO
            // In explophase, every second
            // Contains the info, which machine type represents which color code
            else if (msg instanceof ExplorationInfo)
            {
                infoExploration(in_msg);
            }

            // MACHINE INFO
            // In production phase every 0.25s
            else if (msg instanceof MachineInfo)
            {
                infoMachines(in_msg);
            }
        }

        @Override
        public void connection_lost(IOException e)
        {
            mainLog.info("Handler: Connection lost. Message: " + e.getMessage());
        }

        @Override
        public void timeout()
        {
            mainLog.info("Handler: Timeout");
        }
    }

    /**
     * Thread for Beacon Signal each 2 sec. Started when the private peer can be
     * build (set teamcolor from refbox)
     */
    private class SendBeacon extends Thread
    {
        @Override
        public void run()
        {
            mainLog.debug("Bacon Thread started!");
            while (true)
            {
                try
                {
                    Thread.sleep(2000);
                }
                catch (InterruptedException e)
                {
                    mainLog.fatal("Error in BaconThread while thread sleep.");
                }

                NanoSecondsTimestampProvider nstp = new NanoSecondsTimestampProvider();

                long ms = System.currentTimeMillis();
                long ns = nstp.currentNanoSecondsTimestamp();

                int sec = (int) (ms / 1000);
                long nsec = ns - (ms * 1000000L);

                Time t = Time.newBuilder().setSec(sec).setNsec(nsec).build();

                Pose2D pos = Pose2D.newBuilder().setX(0).setY(0).setOri(0).setTimestamp(t).build();

                BeaconSignal baconSignal = BeaconSignal.newBuilder().
                        setTime(t).
                        setSeq(1).
                        setNumber(1).
                        setPeerName(ROBOT_NAME).
                        setTeamName(TEAM_NAME).
                        setTeamColor(TEAM_COLOR).
                        setPose(pos).
                        build();
                mainLog.debug("Ich bin Nr: " + baconSignal.getNumber()
                              + " Team: " + baconSignal.getTeamName()
                              + " Peer: " + baconSignal.getPeerName()
                              + " Live-Time: " + t.getSec()
                              + "s. PosX: " + baconSignal.getPose().getX()
                              + " PosY: " + baconSignal.getPose().getY()
                              + " PosAngle:" + baconSignal.getPose().getOri());

                ProtobufMessage msg = new ProtobufMessage(2000, 1, baconSignal);
                //peerPublic.enqueue(msg); //zum Test falls privatePeer noch nicht existiert
                peerPrivate.enqueue(msg);
            }
        }
    }

    /**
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

    public void gameState(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);

        try
        {
            game = GameState.parseFrom(array);

            gamePhase = game.getPhase().name();
            gameState = game.getState().name();

//            brokerLocal.sendString(BROKERGAMEPHASE, gamePhase);
//            brokerLocal.sendString(BROKERGAMESTATE, gameState);
            mainLog.debug("Gamestate Name : " + gamePhase + " Gamestate State: " + gameState);

            // Waiting for the first game state message, in which are the colors / temnames defined
            if (!cryptoInitFlag)// first time flag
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
                    mainLog.debug("No equal teamname in gamestate message. Name in cyan message:" + game.getTeamCyan() + "Name in mangenta message: " + game.getTeamMagenta());
                    cryptoInitFlag = false; // reset flag
                    return;
                }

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

                    // Add Handled Messages
                    peerPrivate.<BeaconSignal>add_message(BeaconSignal.class);
                    peerPrivate.<OrderInfo>add_message(OrderInfo.class);
                    peerPrivate.<MachineInfo>add_message(MachineInfo.class);
                    peerPrivate.<MachineReport>add_message(MachineReport.class); //only send!

                    Handler handler = new Handler();
                    peerPrivate.register_handler(handler);

                    // Private Peer created, so start the beaconThread
                    SendBeacon beaconThread = new SendBeacon();
                    beaconThread.setName("ComRefBox_Beacon_Thread");
                    beaconThread.start();
                }
            }
        }
        catch (InvalidProtocolBufferException /*| MqttException*/ e)
        {
            mainLog.fatal("Error while parsing game state or not send to the Broker. Message: " + e.getMessage());
        }
    }

    public void infoExploration(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        ExplorationInfo info;

        mainLog.debug("Exploration info received:");

        try
        {
            info = ExplorationInfo.parseFrom(array);

            List<ExplorationZone> zList = info.getZonesList();
            int[] zarray = new int[12];
            for (int i = 0; i < 12; i++)
            {
                if (zList.get(i).toString().contains("CYAN"))
                {
                    zarray[i] = zList.get(i).getZone().getNumber();
                }
            }
//            brokerLocal.sendString(BROKERZONES, "-Z" + zarray[1]
//                          + "-Z" + zarray[2]
//                          + "-Z" + zarray[3]
//                          + "-Z" + zarray[4]
//                          + "-Z" + zarray[5]
//                          + "-Z" + zarray[6]
//                          + "-Z" + zarray[7]
//                          + "-Z" + zarray[8]
//                          + "-Z" + zarray[9]
//                          + "-Z" + zarray[10]
//                          + "-Z" + zarray[11]
//                          + "-Z" + zarray[12];);
            mainLog.debug("-Z" + zarray[0]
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

            List<ExplorationSignal> sList = info.getSignalsList();

            for (int i = 0; i < 6; i++)
            {
                ExplorationSignal m0 = sList.get(i);
                String lightPatternString = "" + m0.getLights(0).getState().getNumber()
                                            + m0.getLights(1).getState().getNumber()
                                            + m0.getLights(2).getState().getNumber();
                lightPatternMap.put(lightPatternString, m0.getType());
            }
            mainLog.debug("Lichtmuster: " + lightPatternMap.toString());
        }
        catch (InvalidProtocolBufferException ex)
        {
            mainLog.fatal("Error while parsing explo signal. Message: " + ex);
        }
    }

    public void infoMachines(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        try
        {
            MachineInfo mInfo;
            mInfo = MachineInfoProtos.MachineInfo.parseFrom(array);
            mList = mInfo.getMachinesList();
            
            machineLog.debug("MACHINE INFOS recived!");
            for (Machine machine : mList)
            {
                machineLog.debug("Name: " + machine.getName() + "-> Type: " + machine.getType()+"-> Status:"+machine.getState()+"-> Zone:"+machine.getZone());
            }
        }
        catch (InvalidProtocolBufferException ex)
        {
            mainLog.fatal("Error while parsing machine info. Message: " + ex);
        }
    }

    public void recvOrder(ByteBuffer in_msg)
    {
        byte[] array = new byte[in_msg.capacity()];
        in_msg.rewind();
        in_msg.get(array);
        OrderInfo info;

        try
        {
            info = OrderInfo.parseFrom(array);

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

    public void sendDoneJobs()
    {

    }

    public void sendMachines(Mps discovMachine)
    {
        // Da die Methode idToName statisch ist muss sie direkt aus der Klasse aufgerufen werden.
        // Die ID kommt aus dem vom Broker gesendeten Objekt.
        String machineName = Mps.idToName(discovMachine.getId());

        // Das Objekt Maschine über den Broker enthält die Koordinaten
        // Mit der Methode fieldcommander.Zones.zoneDetector() kann die Zone herausgefunden werden. 
        Zones z = new Zones();
        String zoneString = z.zoneDedector(discovMachine.getCoord());
        Zone machineZone;
        switch (zoneString)
        {
            case "Z1": machineZone=Zone.Z1; break;
            case "Z2": machineZone=Zone.Z2; break;
            case "Z3": machineZone=Zone.Z3; break;
            case "Z4": machineZone=Zone.Z4; break;
            case "Z5": machineZone=Zone.Z5; break;
            case "Z6": machineZone=Zone.Z6; break;
            case "Z7": machineZone=Zone.Z7; break;
            case "Z8": machineZone=Zone.Z8; break;
            case "Z9": machineZone=Zone.Z9; break;
            case "Z10": machineZone=Zone.Z10; break;
            case "Z11": machineZone=Zone.Z11; break;
            case "Z12": machineZone=Zone.Z12; break;
            case "Z13": machineZone=Zone.Z13; break;
            case "Z14": machineZone=Zone.Z14; break;
            case "Z15": machineZone=Zone.Z15; break;
            case "Z16": machineZone=Zone.Z16; break;
            case "Z17": machineZone=Zone.Z17; break;
            case "Z18": machineZone=Zone.Z18; break;
            case "Z19": machineZone=Zone.Z19; break;
            case "Z20": machineZone=Zone.Z20; break;
            case "Z21": machineZone=Zone.Z21; break;
            case "Z22": machineZone=Zone.Z22; break;
            case "Z23": machineZone=Zone.Z23; break;
            case "Z24": machineZone=Zone.Z24; break;
            default:
                machineZone=Zone.Z1;
                mainLog.debug("Error in the Zone Case, the default Case set the Zone to 1");
        }
        
        // Das Objekt Maschine über den Broker sendet das Lichtmuster der Maschine
        // Mit einer verkürzten Ifelse-Abfrage wird der Boolean in ein Int geparst.
        int lampRed = (discovMachine.getLamps().isRedOn() ? 1 : 0);
        int lampOrange = (discovMachine.getLamps().isOrangeOn() ? 1 : 0);
        int lampGreen = (discovMachine.getLamps().isGreenOn() ? 1 : 0);
        String lamps = "" + lampRed + lampOrange + lampGreen;
        String typeString=lightPatternMap.get(lamps);

        MachineReportEntry mi = MachineReportEntry
                .newBuilder()
                .setName(machineName)
                .setType(typeString)
                .setZone(machineZone)
                .build();

        machineLog.debug("Send machine to refbox. Name: "+machineName+"Type: "+typeString+"Zone: "+machineZone); 

        MachineReport mr = MachineReport.newBuilder().addMachines(mi).setTeamColor(TEAM_COLOR).build(); //alle bereits erkannte senden(additiv)
//        //ProtobufMessage machineReport = new ProtobufMessage(2000, 61, mr);
//        //peerPrivate.enqueue(machineReport);
    }

    @Override
    public void connectionLost(Throwable thrwbl)
    {
        mainLog.info("Broker ComRefBox: Connection lost");
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
    {
        ByteArrayInputStream b = new ByteArrayInputStream(message.getPayload());

        if (topic.equals(BROKERMACHINE))
        {
            ObjectInputStream o = new ObjectInputStream(b);
            Serializable d = (Serializable) o.readObject();
            discovMachine = (Mps) d;
            sendMachines(discovMachine);
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
    {
        mainLog.info("Broker ComRefBox: delivered");
    }

    @Override
    public void run()
    {
        mainLog.info("Broker ComRefBox: Run");
    }

    public static void main(String[] args) throws AWTException
    {
        ComRefBox r1 = new ComRefBox();
    }
}
