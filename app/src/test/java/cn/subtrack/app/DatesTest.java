package cn.subtrack.app;
import org.junit.Test;
import static org.junit.Assert.*;
public class DatesTest {
    @Test public void monthEnds(){
        assertEquals("2026-02-28",Dates.occurrence("2026-01-31",0,1,1));
        assertEquals("2026-03-31",Dates.occurrence("2026-01-31",0,1,2));
        assertEquals("2028-02-29",Dates.occurrence("2024-02-29",1,1,4));
    }
    @Test public void variousPeriods(){
        assertEquals("2027-02-28",Dates.occurrence("2026-11-30",2,1,1));
        assertEquals("2027-01-05",Dates.occurrence("2026-12-29",3,1,1));
        assertEquals("2027-01-12",Dates.occurrence("2026-12-29",4,14,1));
        assertEquals(14,Dates.gap("2026-12-29","2027-01-12"));
    }
    @Test(expected=IllegalArgumentException.class) public void impossibleDay(){Dates.parse("2026-02-29");}
    @Test public void defaults(){
        Plan p=new Plan();p.name="音乐";p.cents=1200;p.check();
        assertEquals("¥12.00",p.money());assertEquals(12,p.annual(),0);
        assertEquals(27,java.util.Arrays.stream(Plan.library).mapToInt(row->row.length).sum());
    }
}
