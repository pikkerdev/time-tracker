package debi

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.debiConnection
import io.mockk.every
import io.mockk.mockk
import io.mockk.verifyOrder
import org.junit.jupiter.api.Test

class DebiRoutesTest: BaseMocks() {
  val service = mockk<DebiService>(relaxUnitFun = true)
  val routes = DebiRoutes(service)
  val settings = DebiSettings(debiConnection, 2)

  @Test fun `returns settings after every change`() {
    every { service.settings() } returns settings
    val request = DebiConnectionRequest("https://debi.ee", "pbk_1")

    expect(routes.settings()).toEqual(settings)
    expect(routes.connect(request)).toEqual(settings)
    expect(routes.setEnabled(false)).toEqual(settings)
    expect(routes.sync()).toEqual(settings)

    verifyOrder {
      service.connect(request)
      service.setEnabled(false)
      service.sync()
    }
  }
}
