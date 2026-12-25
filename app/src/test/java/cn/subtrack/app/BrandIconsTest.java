package cn.subtrack.app;

import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;

public class BrandIconsTest {
    @Test public void allPresetsHaveDistinctIcons() {
        HashSet<Integer> ids = new HashSet<>();
        for (String[] group : Plan.library) for (String name : group) {
            int id = BrandIcons.resolve(name, "");
            assertNotEquals(name, 0, id);
            assertTrue(name, ids.add(id));
            assertEquals(0, BrandIcons.resolve(name, "VIP"));
        }
        assertEquals(27, ids.size());
    }
    @Test public void customNamesAndAliases() {
        assertEquals(0, BrandIcons.resolve("绘画素材库", ""));
        assertEquals(0, BrandIcons.resolve("未订阅QQ音乐", ""));
        assertEquals(BrandIcons.resolve("QQ 音乐", ""), BrandIcons.resolve(" qq音乐 ", ""));
        assertEquals(BrandIcons.resolve("哔哩哔哩", ""), BrandIcons.resolve("B站", ""));
    }
}
