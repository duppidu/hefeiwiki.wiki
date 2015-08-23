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
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author simon.zeltner
 *
 * Robotino Marker Coordinates Searcher for Robocup 2015 Simon Zeltner HF1A 2015
 * Version 1.0
 *
 * This Program starts a C++ Programm which handles the position of the marker.
 * After the C++ program is started, this program will look for a file (which is
 * created by the C++ program) and read it's input (in this case the
 * X-Coordinates of the Tag) and safe the input into a variable (in this case a
 * double). With the getTagCoordinatesXDouble() method the coordinates can be
 * used in other Programs.
 * 
 * The program is handled by the drive class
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

/**
 * Starts the C++ program to detect the coordinates of the marker
 * @throws IOException 
 */
    public void startCoordinateDetection() throws IOException
      {
        System.out.println("Robotino ALVAR MarkerCoordinates started...");
        try
          {
            ProcessBuilder builder = new ProcessBuilder("./samplemarkerhide"); // Creates a new process with the C++ program 
            builder.directory(new File(PathToProgram));//Sets the directory in which the program is working 
            
            proc = builder.start(); //starts the program

            Thread.sleep(2500);//sleep to make sure the program has enough time to run properly
          } catch (InterruptedException ex)
          {
            System.out.println("Error start C++ program!");
            proc.destroy(); //Shut down the C++ Programm
                f.delete(); //Deletes the file with the ID (Safety-> see documentation)
                startCoordinateDetection();
          }
      }
    
/**
 * Method to terminate everything of this program
 */
    public void terminateCoordinateDetection()
      {

        System.out.println("terminate CoordinateDetection");
        proc.destroy(); //Shut down the C++ Programm
        f.delete(); //Deletes the file with the ID
        System.out.println("C++ program terminated and Coordinatefile deleted...Goodbye!");

      }

    /**
     * Method to get the coordinates from the file the C++ program created and saves the input to variables and returns the coordinates value
     * @return
     * @throws IOException 
     */
    public double coordinatesDetection() throws IOException
      {

        System.out.println("Looking for Tag...");

        if (f.exists() == true)
          {
            System.out.println("Found Tag! Writing coordinates..");
            BufferedReader br = null;
            try
              {
                  if (f.exists() == true)
          {
                br = new BufferedReader(new FileReader(DataName)); //Prepares the file for reading
           
                tagCoordinatesX = br.readLine();//reads out the first line of the file
                if (tagCoordinatesX.length() > 0) //If anything is in the file...
                  {
                    convertStringToDouble(tagCoordinatesX); //the String will be converted to a double
                    System.out.println(tagCoordinatesXDouble);
                    foundMarker = true;//Set trigger
                  }}
              } 
            catch (FileNotFoundException ex)
              {
                  System.out.println("Tag found but no file generatet");
                tagCoordinatesXDouble = 0;
              }
            
            
            finally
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
        else
        {
            System.out.println("File not found");
            // send 0 to the Broker so that we know that no tag is detected
           
            tagCoordinatesXDouble = 0;
         /*   proc.destroy(); //Shut down the C++ Programm
                f.delete(); //Deletes the file with the ID (Safety-> see documentation)
                startCoordinateDetection();*/
        }
        return tagCoordinatesXDouble; //Returns the Coordinates for another class
      }
/**
 * Converts a string to a double value
 * @param machine 
 */
    public void convertStringToDouble(String machine) 
      {
        tagCoordinatesXDouble = Double.parseDouble(machine);
      }

    
/**
 * Instance of the program itself
 * @param args
 * @throws IOException 
 */
    public static void main(String[] args) throws IOException
      {
        MarkerCoordinates mc = new MarkerCoordinates();
        mc.startCoordinateDetection();

      }

  }
