/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package drive;

/**
 *
 * @author Ken.Kaufmann
 */
public class Wayanalyzer {

    Speed speed = new Speed();      // Instanzierung der Übergabeklasse Speed für Auslesen der Geschwindigkeit
    private int[] laserValues = new int[271];
    private int arrayposLeftside = 136;
    private int arrayposRightside = 44;

    public void avoidingDetector() {
        Wayanalyzer wa = new Wayanalyzer();
        if (laserValues[135] < 1000) {
            while (arrayposLeftside <= 226) {
                if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= 350 && laserValues[arrayposLeftside + 1] * Math.sin(arrayposLeftside - 134) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                {
                    wa.avoidRight(); //Vermerk benötigt noch while schlaufe bis ausgewichen

                }
                arrayposLeftside++;
            }

            arrayposLeftside = 136;

            while (arrayposLeftside <= 134) {
                if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= 350 && laserValues[arrayposRightside + 1] * Math.sin(arrayposRightside - 134) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                {

                    wa.avoidLeft(); //Vermerk benötigt noch while schlaufe bis ausgewichen
                }
                arrayposRightside++;
            }

            arrayposLeftside = 44;
        }
    }

    public String avoidLeft() // Methode zur übergabe der Ausweichsgeschwindigkeit nach links wenn ein Hindernis detektiert wird
    {
        String avoidLeftValues = "null";
        if (laserValues[135] <= 1000) {

        }

        return avoidLeftValues;         //Rückgabewert Geschwindigkeit nach links als String
    }

    ;
    
        
     public String avoidRight() // Methode zur übergabe der Ausweichsgeschwindigkeit nach rechts wenn ein Hindernis detektiert wird
    {
        String avoidRightValues = "null";
        if (laserValues[135] <= 1000) {

        }

        return avoidRightValues;        //Rückgabewert Geschwindigkeit nach rechts als String
    }

    ;  
     
      
     
     public boolean routeBlocked() {
        boolean routeIsBlocked = false;

        while (arrayposLeftside < 226 || arrayposRightside < 134) {
            if (laserValues[135] > 2000) //Wenn Distanz grösser als 2000mm wird  Nächste Prüfbedingung eingeleitet
            {
                while (arrayposLeftside <= 226) {
                    if (laserValues[arrayposLeftside] * Math.sin(arrayposLeftside - 135) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                    {

                        routeIsBlocked = true;
                    }
                    arrayposLeftside++;
                }

                arrayposLeftside = 136;

                while (arrayposLeftside <= 134) {
                    if (laserValues[arrayposRightside] * Math.sin(arrayposRightside - 135) <= 350) //Wenn Gegenkateten einenungültigen Wert aufweisen, wrid alternative Route engeleitet
                    {

                        routeIsBlocked = true;
                    }
                    arrayposRightside++;
                }

                arrayposLeftside = 44;

            } else {
                routeIsBlocked = false;
            }
        }

        return routeIsBlocked;
    }
;

}
