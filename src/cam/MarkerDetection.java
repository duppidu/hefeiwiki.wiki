/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package cam;

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */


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
            //System.out.println(builder.command());
            //System.out.println(builder.directory());
            proc = builder.start();

            System.out.println("Robotino ALVAR MarkerDetection started...");
            Thread.sleep(3000);
          } catch (InterruptedException ex)
          {
            Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
          }
      }

    public void killDetection()
      {
        Thread.currentThread().interrupt();// Achtung könnte sein, dass falscher Thread interupptet wird! Je nach dem welcher aktuell ist.

        proc.destroy();

      }

    //Reads the file which is created by the cpp program and saves the files input to the variable result
    public void detection() throws IOException
      {
        File f = new File(DataName);

        if (foundMarker == false)
          {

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
              }
            if (foundMarker == true)
              {
                try
                  {
                    Thread.sleep(200);

                    killDetection();
                  } catch (InterruptedException ex)
                  {
                    Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
                  }
              }
          }

      }

    public static void main(String[] args) throws IOException
      {
        MarkerDetection md = new MarkerDetection();

        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(md, 3000, 200, TimeUnit.MILLISECONDS);

      }

    @Override
    public void run()
      {
        while (!Thread.interrupted())
          {
            try
              {

                detection();
              } catch (IOException ex)
              {
                Logger.getLogger(MarkerDetection.class.getName()).log(Level.SEVERE, null, ex);
              }
          }
      }

    public void init() throws IOException
      {
        System.out.println("Looking for Marker...");
        startDetection();
      }

    public void convertStringToInt(String machine)
      {
        machineTagID = Integer.parseInt(machine);
      }

  }

