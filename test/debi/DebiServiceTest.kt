package debi

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.customer
import db.TestData.debiConnection
import db.TestData.debiInvoice
import db.TestData.invoice
import db.TestData.invoiceRow
import db.TestData.lateFeeRow
import db.TestData.project
import db.TestData.sentToDebi
import debi.DebiInvoice.Status.*
import invoices.Invoice
import invoices.InvoiceRow
import invoices.InvoiceRow.Type.CORRECTION
import invoices.InvoiceRow.Type.TIMEENTRY
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import klite.Config
import klite.crypto.KeyCipher
import klite.crypto.KeyGenerator
import klite.d
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import projects.EUR
import java.io.IOException

class DebiServiceTest: BaseMocks() {
  val service = create<DebiService>()
  val url = debiConnection.url
  val cipher = KeyCipher(KeyGenerator().keyFromSecret(Config["SESSION_SECRET"]))
  val connection = debiConnection.copy(apiKey = cipher.encrypt("pbk_1"))
  val request = DebiConnectionRequest("$url/", " pbk_1 ")
  val company = DebiCompany(connection.companyId, connection.companyName, readOnly = false)

  private fun sync(invoice: Invoice, vararg found: DebiInvoice) {
    every { debiConnectionRepository.current() } returns connection
    every { invoiceRepository.list() } returns listOf(invoice)
    every { debiClient.find(url, "pbk_1", any()) } returns found.toList()
    service.sync()
  }

  @Test fun `connects and stores the key encrypted`() {
    every { debiClient.company(url, "pbk_1") } returns company
    val saved = slot<DebiConnection>()
    every { debiConnectionRepository.save(capture(saved)) } returns 1

    service.connect(request)

    expect(saved.captured).toEqual(debiConnection.copy(apiKey = saved.captured.apiKey, id = saved.captured.id))
    expect(cipher.decrypt(saved.captured.apiKey)).toEqual("pbk_1")
  }

  @Test fun `does not connect with a read-only key or wrong url`() {
    every { debiClient.company(url, "pbk_1") } returns company.copy(readOnly = true)
    expect(assertThrows<IllegalArgumentException> { service.connect(request) }.message).toEqual("debi.errors.readOnly")
    expect(assertThrows<IllegalArgumentException> { service.connect(request.copy(url = "debi.ee")) }.message).toEqual("debi.errors.url")
    verify(exactly = 0) { debiConnectionRepository.save(any()) }
  }

  @Test fun `does not switch to another company when invoices are already in Debi`() {
    every { debiConnectionRepository.current() } returns connection
    every { debiClient.company(url, "pbk_1") } returns company.copy(companyId = "other")
    every { invoiceRepository.hasDebiInvoices() } returns true
    expect(assertThrows<IllegalArgumentException> { service.connect(request) }.message).toEqual("debi.errors.otherCompany")
  }

  @Test fun `sends rows with an amount`() {
    val estonian = customer.copy(legalName = "Customer OÜ", businessRegistryCode = "12345678", vatId = "EE123")
    val rows = listOf(InvoiceRow("DEVELOPER", 15.d, 3.d, 5.d, TIMEENTRY), InvoiceRow("License", 20.d), InvoiceRow("INTERN", 0.d, 2.d, 0.d, TIMEENTRY), lateFeeRow)
    val invoice = invoice.copy(rows = rows, debiKey = "tt-1")
    every { debiClient.save(url, "pbk_1", any()) } returns debiInvoice.copy(netAmount = 45.d)

    expect(service.send(connection, invoice, estonian, project)).toEqual(invoice.copy(debiId = debiInvoice.id, debiNumber = debiInvoice.number))

    verify { debiClient.save(url, "pbk_1", DebiInvoiceRequest("tt-1", DebiCustomer("Customer OÜ", "12345678", "EE123", "EE"), invoice.date, invoice.dueDate, EUR,
      "development", project.name, listOf(DebiInvoiceLine("Arendaja, töötund", 3.d, 5.d), DebiInvoiceLine("License", 1.d, 20.d), DebiInvoiceLine("Late fee", 1.d, 10.d, DebiInvoiceLine.Type.LATE_FEE)))) }
  }

  @Test fun `does not send an invoice without amount`() {
    assertThrows<IllegalArgumentException> { service.send(connection, sentToDebi.copy(rows = emptyList()), customer, project) }
  }

  @Test fun `syncs status, payments and changed amount`() {
    sync(sentToDebi, debiInvoice.copy(status = SENT))
    verify { invoiceRepository.save(sentToDebi.copy(status = Invoice.Status.SENT)) }

    sync(sentToDebi, debiInvoice.copy(status = PARTLY_PAID, openAmount = 8.6.d))
    verify { invoiceRepository.save(sentToDebi.copy(status = Invoice.Status.SENT, paidAmount = 10.d)) }

    sync(sentToDebi, debiInvoice.copy(number = "A-1", netAmount = 12.d))
    val corrected = sentToDebi.copy(debiNumber = "A-1", rows = listOf(invoiceRow, InvoiceRow("Debi", (-3).d, type = CORRECTION)))
    verify { invoiceRepository.save(corrected) }

    sync(corrected, debiInvoice.copy(status = PAID, openAmount = 0.d))
    verify { invoiceRepository.save(sentToDebi.copy(status = Invoice.Status.PAID, paidAmount = 18.6.d)) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }
  }

  @Test fun `does not save unchanged invoices`() {
    sync(sentToDebi, debiInvoice)
    verify(exactly = 0) { invoiceRepository.save(any()) }
    verify { debiConnectionRepository.setSynced(connection) }
  }

  @Test fun `releases time entries of deleted and credited invoices`() {
    sync(sentToDebi)
    sync(sentToDebi, debiInvoice.copy(status = CREDITED, openAmount = 0.d))
    verify(exactly = 2) { invoiceRepository.delete(sentToDebi.id) }
  }

  @Test fun `links own invoices by number and amount, never deleting or taking back their status`() {
    val own = invoice.copy(status = Invoice.Status.SENT)
    val same = debiInvoice.copy(externalId = null, number = invoice.id.value.toString())
    val linked = own.copy(debiId = same.id, debiNumber = same.number)

    sync(own, same)
    verify { debiClient.find(url, "pbk_1", DebiInvoiceQuery(emptySet(), setOf("2026060101"))) }
    verify { invoiceRepository.save(linked) }

    sync(own, same.copy(status = PAID, openAmount = 0.d))
    verify { invoiceRepository.save(linked.copy(status = Invoice.Status.PAID, paidAmount = 18.6.d)) }

    sync(own, same.copy(netAmount = 16.d))
    sync(own)
    verify(exactly = 2) { invoiceRepository.save(any()) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }
  }

  @Test fun `changes nothing when Debi is not available`() {
    every { debiConnectionRepository.current() } returns connection
    every { invoiceRepository.list() } returns listOf(sentToDebi)
    every { debiClient.find(any(), any(), any()) } throws DebiException("debi.errors.unavailable", IOException())
    service.sync()
    verify { debiConnectionRepository.setSyncError(connection, "debi.errors.unavailable") }
    verify(exactly = 0) { invoiceRepository.delete(any()); invoiceRepository.save(any()) }
  }

  @Test fun `does not sync when turned off`() {
    every { debiConnectionRepository.current() } returns connection.copy(enabled = false)
    service.sync()
    verify(exactly = 0) { debiClient.find(any(), any(), any()) }
  }
}
