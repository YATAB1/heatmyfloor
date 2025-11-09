
package org.example.domain.models.piece;

/**
 *
 * @author HAJAR KADDOURI
 */
public class Point {
    private double x;
    private double y;
    
    public Point(double x, double y)
            {
                this.x = x;
                this.y = y;
            }
    
    public Point(Point autre)
            {
                this.x = autre.x;
                this.y = autre.y;
            }
    
    public double getX()
            {
                return x;
            }
    
    public double getY()
            {
                return y;
            }
    
    public void setX(double x)
            {
                this.x = x;
            }
    
    public void setY(double y)
            {
                this.y = y;
            }
    
    public String toString()
            {
                return "(" + x + "," + y + ")";
            }
}
