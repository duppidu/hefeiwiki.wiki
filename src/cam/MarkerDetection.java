/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package cam;

import comm.MqttCom;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.eclipse.paho.client.mqttv3.MqttException;

/**
 *
 * @author simon.zeltner
 */
public class MarkerDetection implements Runnable
  {

    private String DataName = "/home/user/alvar-2.0.0-sdk-linux64-gcc44/bin/MachineID.txt";
    private String PathToProgram = "/home/user/alvar-2.0.0-sdk-linux64-gcc44/bin/";
    private String terminal = "/bin/bash";
    private String machineID;
    private int machineTagID;
    private boolean foundMarker = false;
    private Process proc;
    private ScheduledExecutorService scheduler; //Unschön, kann das anders gelöst werden? Sprich Scheduler an anderem Ort einpflanzen?

    //MQTT Section
    MqttCom mqtt;

    private String pathMqtt = "/robo/local/cam/MachineId";
    private String ipMqttLocal = "tcp://192.168.0.201:1883";
    private String mqttUser = "MachineTagDetection";

    //Constructor with Init Method
    public MarkerDetection() throws IOException
      {
        init();

      }

//Starts a cpp programm
    public void startDetection() throws IOException
      {

        try
          {
            ProcessBuilder builder = new ProcessBuilder("./samplemarkerdetector");
            builder.directory(new File(PathToProgram));
            proc = builder.start();
            Thread.sleep(3000);
          } catch (InterruptedException ex)
          {
            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
          }
      }

    public void terminateDetection()
      {

        System.out.println("terminate MarkerDetection");
        proc.destroy();
        scheduler.shutdownNow();

      }

    //Reads the file which is created by the cpp program and saves the files input to the variable result
    public void detection() throws IOException
      {

        System.out.println("Looking for Marker...");
        File f = new File(DataName);

        if (f.exists() == true)
          {
            BufferedReader br = null;
            try
              {
                br = new BufferedReader(new FileReader(DataName));
                machineID = br.readLine();
                if (machineID.length() > 0)
                  {
                    convertStringToInt(machineID);
                    System.out.println("Found Tag: " + machineTagID);
                    foundMarker = true;
                  }
              } catch (FileNotFoundException ex)
              {
                Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
              } finally
              {
                try
                  {
                    br.close();
                  } catch (IOException ex)
                  {
                    Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                  }

              }
            if (foundMarker == true)
              {

                try {
                    f.delete();
                    mqttCom();
                    Thread.sleep(500);
                    terminateDetection();
                  } catch (InterruptedException ex) {
                    Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                  }

              }
          }

      }

    public static void main(String[] args) throws IOException
      {
        MarkerDetection md = new MarkerDetection();

      }

    @Override
    public void run()
      {
        try
          {
            detection();

          } catch (IOException ex)
          {

            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
          }

      }

    public void init() throws IOException
      {
        System.out.println("Robotino ALVAR MarkerDetection started...");

        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(this, 1000, 1000, TimeUnit.MILLISECONDS);

        startDetection();
      }

    public void convertStringToInt(String machine)
      {
        machineTagID = Integer.parseInt(machine);
      }

    public void mqttCom()
      {
          System.out.println("Send Tag ID to MQTT Brooker...");
        try
          {
            mqtt = new MqttCom(ipMqttLocal, mqttUser);
            mqtt.send(pathMqtt, machineTagID);
          } catch (MqttException ex)
          {
            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
          }
      }
  }
