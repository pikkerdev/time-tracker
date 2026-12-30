package debi

import auth.Access
import invoices.Invoice
import invoices.InvoiceId
import invoices.InvoiceRepository
import invoices.InvoiceView
import klite.annotations.DELETE
import klite.annotations.GET
import klite.annotations.POST
import klite.annotations.PathParam
import users.AuthRole.ADMIN

@Access(ADMIN)
class DebiRoutes(private val service: DebiService, private val invoiceRepository: InvoiceRepository) {
  @GET fun settings() = service.settings()

  @POST fun connect(req: DebiConnectionRequest): DebiSettings {
    service.connect(req)
    return service.settings()
  }

  @POST("/enabled") fun setEnabled(enabled: Boolean): DebiSettings {
    service.setEnabled(enabled)
    return service.settings()
  }

  @POST("/sync") fun sync(): DebiSettings {
    service.sync()
    return service.settings()
  }

  @GET("/invoices") fun invoices(): List<InvoiceView> = invoiceRepository.listDebiAttention()

  @POST("/invoices/:id/send") fun send(@PathParam id: InvoiceId): Invoice = service.send(id)

  @DELETE("/invoices/:id") fun cancel(@PathParam id: InvoiceId) = service.cancel(id)

  @POST("/invoices/:id/credited") fun resolveCredited(@PathParam id: InvoiceId, billAgain: Boolean) = service.resolveCredited(id, billAgain)
}
