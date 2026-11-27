package com.example

import com.example.protocol.RemoteAction
import com.example.protocol.Tx20ProtocolConstants
import com.example.viewmodel.OperatingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `remote actions map to exact protocol codes`() {
        assertEquals(RemoteAction.POWER, RemoteAction.fromCode("POWER"))
        assertEquals(RemoteAction.HOME, RemoteAction.fromCode("HOME"))
        assertEquals(RemoteAction.BACK, RemoteAction.fromCode("BACK"))
        assertEquals(RemoteAction.MENU, RemoteAction.fromCode("MENU"))
        assertEquals(RemoteAction.VOL_UP, RemoteAction.fromCode("VOL_UP"))
        assertEquals(RemoteAction.MUTE, RemoteAction.fromCode("MUTE"))
        assertNull(RemoteAction.fromCode("UNKNOWN_KEY"))
    }

    @Test
    fun `operating mode keys round-trip accurately`() {
        assertEquals(OperatingMode.REMOTE, OperatingMode.fromKey("REMOTE"))
        assertEquals(OperatingMode.RECEIVER, OperatingMode.fromKey("RECEIVER"))
        assertNull(OperatingMode.fromKey(null))
        assertNull(OperatingMode.fromKey("INVALID"))
    }

    @Test
    fun `protocol constants match expected local Wi-Fi ports`() {
        assertEquals(51725, Tx20ProtocolConstants.DEFAULT_TCP_PORT)
        assertEquals(51724, Tx20ProtocolConstants.DISCOVERY_UDP_PORT)
        assertEquals("_tx20pro._tcp.", Tx20ProtocolConstants.SERVICE_TYPE)
    }
}
