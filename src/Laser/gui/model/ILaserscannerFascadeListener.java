
package Laser.gui.model;

import Laser.scandatahandling.coordinates.CoordinatesScandata;
import Laser.scandatahandling.lineExtraction.ExtractedLine;
import Laser.scandatahandling.lineExtraction.Straight;
import java.util.List;

/**
 *
 * @author Simon Bühlmann
 */
public interface ILaserscannerFascadeListener
{
    public void newMeasurementData(List<CoordinatesScandata> datas);
    
    public void newExtractedStraightsData(List<ExtractedLine> datas);
    
    public void laserConnectionChanged(boolean isConnected);
}
