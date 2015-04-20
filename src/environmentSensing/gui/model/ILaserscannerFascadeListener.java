
package environmentSensing.gui.model;

import environmentSensing.scandatahandling.coordinates.CoordinatesScandata;
import environmentSensing.scandatahandling.lineExtraction.ExtractedLine;
import environmentSensing.scandatahandling.lineExtraction.Straight;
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
