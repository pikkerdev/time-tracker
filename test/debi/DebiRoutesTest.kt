package debi

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.debiConnection
import db.TestData.invoiceView
import db.TestData.sentToDebi
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.Test

class DebiRoutesTest: BaseMocks() {
  val service = mockk<DebiService>(relaxUnitFun = true)
  val routes = DebiRoutes(service, invoiceRepository)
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

  @Test fun `invoices that need attention`() {
    every { invoiceRepository.listDebiAttention() } returns listOf(invoiceView)
    every { service.send(sentToDebi.id) } returns sentToDebi

    expect(routes.invoices()).toEqual(listOf(invoiceView))
    expect(routes.send(sentToDebi.id)).toEqual(sentToDebi)
    routes.cancel(sentToDebi.id)
    routes.resolveCredited(sentToDebi.id, true)

    verify {
      service.cancel(sentToDebi.id)
      service.resolveCredited(sentToDebi.id, true)
    }
  }
}
