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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author simon.zeltner
 *
 * Robotino Marker Coordinates Searcher for RObocup 2015 Simon Zeltner HF1A 2015
 * Version 1.0
 *
 * This Program starts a C++ Programm which handles the position of the marker.
 * After the C++ program is started, this program will look for a file (which is
 * created by the C++ program) and read it's input (in this case the
 * X-Coordinates of the Tag) and safe the input into a variable (in this case a
 * double). With the getTagCoordinatesXDouble() method the coordinates can be
 * used in other Programs.
 */
public class MarkerCoordinates
  {

    private String DataName = "/home/robotino/alvar-2.0.0-sdk-linux64-gcc44/bin/MachineCoordinatesX.txt"; //Path to the File which will be read out
    private String PathToProgram = "/home/robotino/alvar-2.0.0-sdk-linux64-gcc44/bin/";//Path to the C++ Program which will be started
    private String tagCoordinatesX;//XCoordinates as a String
    private double tagCoordinatesXDouble;//XCoordinates as a double
    private boolean foundMarker = false;//Triggered if a marker was found
    private Process proc;//Process of the C++ programm
    File f = new File(DataName);

//Starts a cpp programm
    public void startCoordinateDetection() throws IOException
      {
        System.out.println("Robotino ALVAR MarkerCoordinates started...");
        try
          {
            ProcessBuilder builder = new ProcessBuilder("./samplemarkerhide");
            builder.directory(new File(PathToProgram));
            proc = builder.start();

            Thread.sleep(2500);
          } catch (InterruptedException ex)
          {
            System.out.println("Error start C++ program!");
          }
      }

    public void terminateCoordinateDetection()
      {

        System.out.println("terminate CoordinateDetection");
        proc.destroy(); //Shut down the C++ Programm
        f.delete(); //Deletes the file with the ID
        System.out.println("C++ program terminated and Coordinatefile deleted...Goodbye!");

      }

    //Reads the file which is created by the cpp program and saves the files input to the variable result
    public double coordinatesDetection() throws IOException
      {

        System.out.println("Looking for Tag...");

        if (f.exists() == true)
          {
            System.out.println("Found Tag! Writing coordinates..");
            BufferedReader br = null;
            try
              {
                br = new BufferedReader(new FileReader(DataName));
                tagCoordinatesX = br.readLine();
                if (tagCoordinatesX.length() > 0)
                  {
                    convertStringToDouble(tagCoordinatesX);
                    System.out.println(tagCoordinatesXDouble);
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
        return tagCoordinatesXDouble;
      }

    public void convertStringToDouble(String machine)
      {
        tagCoordinatesXDouble = Double.parseDouble(machine);
      }

    public double getTagCoordinatesXDouble()
      {
        return tagCoordinatesXDouble;
      }

    public static void main(String[] args) throws IOException
      {
        MarkerCoordinates mc = new MarkerCoordinates();

      }

  }
