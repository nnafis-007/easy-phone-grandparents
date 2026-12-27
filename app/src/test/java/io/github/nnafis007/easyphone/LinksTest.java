package io.github.nnafis007.easyphone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LinksTest {
    private static void yt(int kind, String id, String url) {
        assertEquals(url, kind, Links.youtube(url).kind);
        assertEquals(url, id, Links.youtube(url).id);
    }

    @Test public void youtubeLinks() {
        yt(Links.VIDEO, "dQw4w9WgXcQ", "https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=10s");
        yt(Links.VIDEO, "dQw4w9WgXcQ", "https://youtu.be/dQw4w9WgXcQ?si=abc_123");
        yt(Links.VIDEO, "dQw4w9WgXcQ", "Watch this https://youtu.be/dQw4w9WgXcQ");
        yt(Links.VIDEO, "dQw4w9WgXcQ", "m.youtube.com/shorts/dQw4w9WgXcQ?feature=share");
        yt(Links.VIDEO, "dQw4w9WgXcQ", "https://youtube.com/live/dQw4w9WgXcQ");
        yt(Links.VIDEO, "dQw4w9WgXcQ", "https://www.youtube.com/watch?list=PL1234567890ab&v=dQw4w9WgXcQ");
        yt(Links.PLAYLIST, "PL1234567890ab", "https://youtube.com/playlist?list=PL1234567890ab&si=x");
        yt(Links.OTHER, "", "https://www.youtube.com/@somechannel");
        yt(Links.NONE, "", "https://example.com/watch?v=dQw4w9WgXcQ");
        yt(Links.NONE, "", "https://evil.com/youtube.com/watch?v=dQw4w9WgXcQ");
        yt(Links.NONE, "", "https://youtu.be/');alert(1)//");
        yt(Links.NONE, "", "");
        yt(Links.NONE, "", null);
    }

    @Test public void phoneNumbers() {
        assertEquals("8801712345678", Links.international("01712-345678"));
        assertEquals("8801712345678", Links.international("+880 1712 345678"));
        assertEquals("8801712345678", Links.international("008801712345678"));
        assertEquals("8801712345678", Links.international("8801712345678"));
        assertEquals("8801712345678", Links.international("1712345678"));
        assertEquals("8801712345678", Links.international("০১৭১২৩৪৫৬৭৮"));
        assertEquals("14155550123", Links.international("+1 (415) 555-0123"));
        assertTrue(Links.sameNumber("+8801712345678", "01712345678"));
        assertFalse(Links.sameNumber("+8801712345678", "01712345679"));
        assertFalse(Links.sameNumber("", ""));
    }

    @Test public void messengerNames() {
        assertEquals("rahim.uddin", Links.messenger("rahim.uddin"));
        assertEquals("rahim.uddin", Links.messenger("https://m.me/rahim.uddin?x=1"));
        assertEquals("rahim.uddin", Links.messenger("https://www.facebook.com/rahim.uddin/"));
        assertEquals("100012345", Links.messenger("https://www.facebook.com/profile.php?id=100012345&sk=about"));
        assertEquals("100012345", Links.messenger("https://www.messenger.com/e2ee/t/100012345"));
        assertEquals("100012345", Links.messenger("https://www.messenger.com/t/100012345"));
        assertEquals("", Links.messenger("https://www.facebook.com/share/1AbCd/"));
        assertEquals("", Links.messenger("two words"));
        assertEquals("", Links.messenger(""));
    }
}
