package stateMachine;

import java.util.logging.Level;
import java.util.logging.Logger;
import main.Main;

//Package Imports
import cam.MarkerDetection;
import cam.ColorDetectionRobiRdy;

//MQTT Imports
import comm.MqttCom;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * Lukas Hofmann
 */
public class PoeStateMachine implements Runnable, MqttCallback
  {

    //Variablen Deklarieren

    MqttCom mqtt;
    private boolean inPosField = false;
    private boolean backwards = false;
    private boolean approachIn = false;
    private boolean markerDetection = false;
    private boolean colorDetection = false;
    private String pathActions = "/robo/local/pos/actions";
    private String pathInPos = "/robo/local/pos/inpos";
    private String pathTag = "/robo/local/cam/tag";
    private String pathColor = "/robo/local/cam/color";
    private String pathOutput = "/robo/local/pos/output";
    private String brokerIp = "tcp://" + Main.cfg.robotIp + ":1883";
    private String clientId = "PoeRefBox";
    MarkerDetection md;
    ColorDetectionRobiRdy cd;

    /**
     * Default Konstruktor: Baut eine MQTT Verbindung mit dem Brocker, Startet
     * einen Thread und subscribet sich auf die entsprechenden Topics
     *
     * @throws MqttException
     */
    public PoeStateMachine() throws MqttException
      {
        mqtt = new MqttCom(brokerIp, clientId);

        Main.exSrv.scheduleAtFixedRate(this, 0, 75, TimeUnit.MILLISECONDS);
        mqtt.setCallback(this, pathActions);
        mqtt.setCallback(this, pathInPos);
        mqtt.setCallback(this, pathTag);
        mqtt.setCallback(this, pathColor);

      }

    /**
     * handle Tag: Wird durch die Message arrived Methode aufgerufen und
     * überprüft das erkannte ALVAR Tag auf Input oder Output. Wird ein Input
     * erkannt, wird die Maschine angefahren. Wird ein Output erkannt wird um
     * die Maschine herum gefahren
     *
     * @param message MQTT Nachricht die Vom Broker kam
     */
    public void handleTag(MqttMessage message)
      {
        int id;
        id = Integer.parseInt(message.toString());

        if (id == 1 || id == 17 || id == 33 || id == 177 || id == 65 || id == 81 || id == 97 || id == 113 || id == 129 || id == 145 || id == 161 || id == 49)
          {

            approachIn = true;
          }
        if (id == 2 || id == 18 || id == 34 || id == 178 || id == 66 || id == 82 || id == 98 || id == 114 || id == 130 || id == 146 || id == 162 || id == 50)
          {
            System.out.println("Output Tag erkannt");
            System.out.println("Umfahren der Maschine nicht Unterstützt");
          }
      }

    /**
     * Run Methode für den Scheduler Die MQTT Send Befehle wurden hierhin
     * ausgelagert, da sie in der Message arrived Methode Fehler verursachten
     */
    @Override
    public void run()
      {
        if (inPosField)
          {
            try
              {
                mqtt.sendString(pathActions, "explore");
              } catch (MqttException ex)
              {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
              }
            inPosField = false;
          }
        if (approachIn)
          {
            try
              {
                mqtt.sendString(pathActions, "approach");
              } catch (MqttException ex)
              {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
              }
            approachIn = false;
          }
        if (markerDetection)
          {
            try
              {
                md = new MarkerDetection();
              } catch (IOException ex)
              {
                System.out.println(ex);
              }
            markerDetection = false;
          }
        if (colorDetection)
          {
            //cd = new ColorDetectionRobiRdy();
            try
              {
                mqtt.sendString(pathColor, "start");
              } catch (MqttException ex)
              {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
              }
            colorDetection = false;

          }
        if (backwards)
          {
            try
              {
                mqtt.sendString(pathActions, "backwards");
              } catch (MqttException ex)
              {
                Logger.getLogger(PoeStateMachine.class.getName()).log(Level.SEVERE, null, ex);
              }
            backwards = false;
          }
      }
    /*
     MQTT interface Methods
     */

    @Override
    public void connectionLost(Throwable thrwbl)
      {
        throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
      }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception
      {
          System.out.println("StateMessage:"+message);
        if (topic.equals(pathActions))
          {

          }
        if (topic.equals(pathInPos))
          {

            if (message.toString().equals("field"))
              {
                inPosField = true;
              }
            if (message.toString().equals("mps"))
              {
                markerDetection = true;

              }
            if (message.toString().equals("belt"))
              {
                colorDetection = true;
              }
          }

        if (topic.equals(pathTag))
          {
            handleTag(message);
          }
        if (topic.equals(pathColor))
          {
            System.out.println("Backwards StateMasch");
            backwards = true;
          }

      }

    @Override
    public void deliveryComplete(IMqttDeliveryToken imdt)
      {
        //throw new UnsupportedOperationException("Not supported yet."); //To change body of generated methods, choose Tools | Templates.
      }

    public static void main(String[] args)
      {

      }
  }
