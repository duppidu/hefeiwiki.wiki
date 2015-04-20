/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package stateMachine;

/**
 *
 * @author Michael Johner, Ramon Däster
 */
public class StateMachine
{
    private String state, subState;
    private boolean inSetup, inExploration, inProduction;

    /**
     * In dieser Methode werden die verschiedenen Zustände im Spiel und deren
     * Subzustände des Robotinos gehandelt.
     */
    public void handle()
    {
        switch (state)
        {
            case "Setup":

                switch (subState)
                {
                    case "Work":
                        
                        break;
                    case "Break":
                        
                        break;
                    case "Error":
                        
                        break;
                    default:
                        
                        break;
                }
                inSetup = true;
                break;
            case "Exploration":

                switch (subState)
                {
                    case "Work":
                        
                        break;
                    case "Break":
                        
                        break;
                    case "Error":
                        
                        break;
                    default:
                        
                        break;
                }

                inExploration = true;
                break;

            case "Production":

                switch (subState)
                {
                    case "Work":
                        
                        break;
                    case "Break":
                        
                        break;
                    case "Error":
                        
                        break;
                    default:
                        
                        break;
                }
                inProduction = true;
                break;
            default:

                break;
        }
    }
}
