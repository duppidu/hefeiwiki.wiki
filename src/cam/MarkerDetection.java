/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package cam;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import main.StartUp;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttMessage;

/**
 *
 * @author simon.zeltner Robotino Project 2015 ALVAR Markerdetection Java
 * Program
 *
 */
public class MarkerDetection implements Runnable
{

    private String DataName = "/home/robotino/alvar-2.0.0-sdk-linux64-gcc44/bin/MachineID.txt"; //Path to the file which will be read out
    private String PathToProgram = "/home/robotino/alvar-2.0.0-sdk-linux64-gcc44/bin/"; //Path to the C++ program
    private String machineID; //Saved Machine ID as String
    private String timeOutMessage = "MarkerDetection Timeout";
    private int machineIDInt; //Saved Machine ID as Int
    private boolean foundMarker = false; //triggerVariable
    private boolean timeOut;
    private Process proc; //Process of the  C++ program
    File f = new File(DataName); //Storage file of the ID
    private ScheduledExecutorService scheduler;

    //MQTT Section
    MqttClient mqttClient;
    MqttMessage message;

    private String pathMqtt = "/robo/local/cam/tag"; //Topic in the MQTT Server
    private String ipMqttLocal = "tcp://" + StartUp.cfg.robotIp + ":1883"; //IP of the MQTT Server
    private String mqttUser = "MachineTagDetection"; //Username on the MQTT Server

    /**
     * Default Constructor which starts automatically the init() Method
     *
     * @throws IOException
     */
    public MarkerDetection() throws IOException
    {
        init();

    }

    /**
     * This method starts the C++ program which does the markerdetection
     *
     * @throws IOException
     */
    public void startDetection() throws IOException
    {

        try
        {
            ProcessBuilder builder = new ProcessBuilder("./samplemarkerdetector"); // Instance of a new process with the markerdetectionPorgram
            builder.directory(new File(PathToProgram)); //Directory in which the process is operating
            proc = builder.start(); //Start of the process
            Thread.sleep(2500); //Sleep to make sure the program is properly running
        } catch (InterruptedException ex)
        {
            System.out.println("Error start C++ program!");
        }
    }

    /**
     * This method is used to kill the process and the own thread of this
     * program
     */
    public void terminateDetection()
    {

        System.out.println("terminate MarkerDetection");
        proc.destroy(); //Shut down the C++ Programm
        f.delete(); //Deletes the file with the ID (Safety-> see documentation)
        System.out.println("Shutdown Scheduler");
        scheduler.shutdownNow();//Shuts down the scheduler of the Java program

    }

    /**
     * Whis method reads the file which is created by the c++ program and saves
     * the files input to variables
     *
     * @throws IOException
     */
    public void detection() throws IOException, InterruptedException
    {
        long systemTime = System.currentTimeMillis();
        long timeOutTime = systemTime + 10000;

        System.out.println("Looking for Marker...");

        if (f.exists() == true) //Detects if the file of the C++ program exists 
        {
            BufferedReader br = null;
            try
            {
                br = new BufferedReader(new FileReader(DataName));
                machineID = br.readLine(); //Safes the ID to a String
                if (machineID.length() > 0)//Checks if something is in the file
                {
                    convertStringToInt(machineID); //Safes the ID also as an Int
                    System.out.println("Found Tag: " + machineIDInt);
                    foundMarker = true; //triggervariable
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

            /**
             * As soon as the triggervariable has been triggered, the ID will bi
             * sent to the MQTT Broker
             */
            if (foundMarker == true)
            {

                try
                {

                    mqttSend(); //Sends the Data to the MQTT Broker
                    Thread.sleep(1000);// Sleep to make sure the data has been arrived

                    terminateDetection(); //shut down all
                } catch (InterruptedException ex)
                {

                }

            }
        } /**
         * As soon the timeout time has been reached and no file exists, the
         * timeOut variable will be switched to true
         */
        else if (f.exists() == false && System.currentTimeMillis() == timeOutTime)
        {
            timeOut = true;
            mqttSend();
        }

    }

    /**
     * Instance of the program so it runs standalone
     *
     * @param args
     * @throws IOException
     */
    public static void main(String[] args) throws IOException
    {
        MarkerDetection md = new MarkerDetection();

    }

    /**
     * As long the program is running, this method will be repeated
     */
    @Override
    public void run()
    {
        try
        {
            if (proc.isAlive()) //checks if the process is still running
            {
                try
                {
                    detection(); //runns detection
                } catch (InterruptedException ex)
                {
                    Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                }
            } else
            {
                System.out.println("Error: C++ program not started!");
            }
        } catch (IOException ex)
        {

            System.out.println("Detection Error!");
        }

    }

    /**
     * This method initializes the thread of the program and runs the
     * startDetection method
     *
     * @throws IOException
     */
    public void init() throws IOException
    {
        System.out.println("Robotino ALVAR MarkerDetection started...");

        StartUp.exSrv.scheduleAtFixedRate(this, 1000, 1000, TimeUnit.MILLISECONDS);

        startDetection();
    }

    /**
     * Can convert a string to an int
     *
     * @param machine
     */
    public void convertStringToInt(String machine)
    {
        machineIDInt = Integer.parseInt(machine);
    }

    /**
     * This metho is used to send the data to the MQTT Broker
     */
    public void mqttSend() throws InterruptedException
    {
        System.out.println("Send Tag ID to MQTT Brooker...");

        {
            try
            {
                MqttMessage message = new MqttMessage();//Creates a new MQTT message

                mqttClient = new MqttClient(ipMqttLocal, mqttUser); // Creates the connection to the MQTT Server 
                mqttClient.connect();//Connects to the MQTT Server
                if (mqttClient.isConnected())
                {
                    if (timeOut == false)
                    {
                        message.setPayload(machineID.getBytes());//Defines the MachineID as the content of the message
                        Thread.sleep(200);
                        mqttClient.publish(pathMqtt, message); //as soon the as the connection is established the message will bi sent/published to the MQTT Broker
                        try
                        {
                            Thread.sleep(500); // Sleep to make sure the message has enough time to arrive
                        } catch (InterruptedException ex)
                        {
                            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                        }
                    } else
                    {
                        message.setPayload(timeOutMessage.getBytes());//Defines the TimeOutMessage as the content of the message
                        Thread.sleep(200);
                        mqttClient.publish(pathMqtt, message); //as soon the as the connection is established the message will bi sent/published to the MQTT Broker
                        try
                        {
                            Thread.sleep(500); // Sleep to make sure the message has enough time to arrive
                        } catch (InterruptedException ex)
                        {
                            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                        }
                    }
                    mqttClient.disconnect(); //Disconnect form the MQTT Topic
                    mqttClient.close();//Close the connection to the MQTT Server
                }
            } catch (MqttException ex)
            {
                System.out.println("Error MQTT Send!");
            }

        }

    }

}
