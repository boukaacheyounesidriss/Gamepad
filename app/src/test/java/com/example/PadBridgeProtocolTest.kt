package com.example

import com.example.model.PadButton
import com.example.model.UdpProtocol
import com.example.util.QrCodeEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PadBridgeProtocolTest {

  @Test
  fun qrPayloadRoundTrip() {
    val payload = UdpProtocol.buildQrPayload("192.168.1.42", 8989, "4821")
    val parsed = UdpProtocol.parseQrPayload(payload)
    assertNotNull(parsed)
    assertEquals("192.168.1.42", parsed?.ip)
    assertEquals(8989, parsed?.port)
    assertEquals("4821", parsed?.pin)
  }

  @Test
  fun qrPayloadRejectsInvalidScheme() {
    assertNull(UdpProtocol.parseQrPayload("https://example.com"))
  }

  @Test
  fun qrEncoderProducesExpectedVersionSizeAndFinderCorners() {
    val payload = UdpProtocol.buildQrPayload("192.168.1.42", 8989, "4821")
    val matrix = QrCodeEncoder.encode(payload)
    // 32 chars fits cleanly inside QR Version 3-M (29x29)
    assertEquals(29, matrix.size)
    assertEquals(29, matrix[0].size)
    // Top-left finder corner (0,0) and inner center (3,3) must be dark
    assertTrue(matrix[0][0])
    assertTrue(matrix[3][3])
    // Bottom-left finder corner
    assertTrue(matrix[28][0])
    // Top-right finder corner
    assertTrue(matrix[0][28])
    // Mandatory dark module at (8, size - 8)
    assertTrue(matrix[21][8])
  }

  @Test
  fun padButtonWireKeysRoundTrip() {
    PadButton.entries.forEach { btn ->
      assertEquals(btn, PadButton.fromWireKey(btn.wireKey))
    }
  }
}
