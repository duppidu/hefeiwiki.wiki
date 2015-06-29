
package Laser.scandatahandling.filters;

import Laser.scandatahandling.IScanReflectionData;
import java.util.List;

/**
 *
 * @author sdb
 */
public interface IScanReflectionsFilter
{
    public  List<IScanReflectionData> filter(List<IScanReflectionData> data) throws Exception;
}
