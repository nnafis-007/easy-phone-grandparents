package io.github.nnafis007.easyphone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CallButtonsTest {
    @Test public void buttons() {
        assertEquals(CallButtons.VOICE, CallButtons.kind("com.whatsapp:id/voice_call", null));
        assertEquals(CallButtons.VIDEO, CallButtons.kind("com.whatsapp:id/menuitem_video_call", null));
        assertEquals(CallButtons.VOICE, CallButtons.kind(null, "Voice call"));
        assertEquals(CallButtons.VIDEO, CallButtons.kind(null, "Video call, Rahim"));
        assertEquals(CallButtons.VOICE, CallButtons.kind(null, "ভয়েস কল"));
        assertEquals(CallButtons.VOICE, CallButtons.kind(null, "ভ\u09DFেস কল"));
        assertEquals(CallButtons.VOICE, CallButtons.kind(null, "ভ\u09AF\u09BCেস কল"));
        assertEquals(CallButtons.VIDEO, CallButtons.kind(null, "ভিডিও কল"));
        assertEquals(CallButtons.EITHER, CallButtons.kind(null, "Call"));
        assertEquals(CallButtons.NONE, CallButtons.kind("com.whatsapp:id/menuitem_overflow", "More options"));
        assertEquals(CallButtons.NONE, CallButtons.kind(null, "Callum"));
        assertEquals(CallButtons.NONE, CallButtons.kind(null, null));
    }

    @Test public void menusNeedTheWholeLabel() {
        assertTrue(CallButtons.isMenuItem(CallButtons.VOICE, "Voice call"));
        assertFalse(CallButtons.isMenuItem(CallButtons.VOICE, "Missed voice call"));
        assertFalse(CallButtons.isMenuItem(CallButtons.VOICE, "Video call"));
    }

    @Test public void confirmNeverPressesCancel() {
        assertTrue(CallButtons.isConfirm("CALL"));
        assertFalse(CallButtons.isConfirm("Cancel"));
        assertFalse(CallButtons.isConfirm("বাতিল"));
        assertFalse(CallButtons.isConfirm(""));
    }
}
