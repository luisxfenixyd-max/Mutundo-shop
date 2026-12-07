package com.example

import com.example.model.Product
import com.example.model.Store
import com.example.util.AngolaUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun normalizeAngolaPhone_handlesNationalAndInternationalFormats() {
    assertEquals("244923111222", AngolaUtils.normalizeAngolaPhone("923 111 222"))
    assertEquals("244923111222", AngolaUtils.normalizeAngolaPhone("0923111222"))
    assertEquals("244923111222", AngolaUtils.normalizeAngolaPhone("+244 923-111-222"))
    assertEquals("244923111222", AngolaUtils.normalizeAngolaPhone("244923111222"))
  }

  @Test
  fun formatDisplayPhone_formatsAngolanNumberCleanly() {
    assertEquals("+244 923 111 222", AngolaUtils.formatDisplayPhone("923111222"))
  }

  @Test
  fun productAvailability_checksStatusAndQuantity() {
    val available = Product(id = "1", status = "available", quantity = 3)
    val zeroQty = Product(id = "2", status = "available", quantity = 0)
    val soldOut = Product(id = "3", status = "sold_out", quantity = 5)
    assertTrue(available.isAvailable)
    assertFalse(zeroQty.isAvailable)
    assertFalse(soldOut.isAvailable)
  }

  @Test
  fun storeFormattedLocation_combinesMarketMunicipalityProvince() {
    val store = Store(
      market = "Praça do Mutundo",
      municipality = "Lubango",
      province = "Huíla",
    )
    assertEquals("Praça do Mutundo, Lubango, Huíla", store.formattedLocation())
  }
}
