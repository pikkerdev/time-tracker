package debi

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.customer
import db.TestData.debiConnection
import db.TestData.debiInvoice
import db.TestData.invoice
import db.TestData.project
import db.TestData.queuedForDebi
import db.TestData.sentToDebi
import debi.DebiInvoice.Status.*
import invoices.Invoice
import invoices.Invoice.DebiState
import invoices.InvoiceRow
import invoices.InvoiceRow.Type.TIMEENTRY
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import klite.Config
import klite.Decimal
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
  val timeRow = InvoiceRow("DEVELOPER", 15.d, 3.d, 5.d, TIMEENTRY)
  val fixedPriceInDebi = sentToDebi.copy(rows = listOf(timeRow.copy(amount = 0.d, rate = 0.d)), fixedPrice = true, debiBilled = 0.d, debiUnpaid = 0.d)
  val refused = queuedForDebi.copy(debiState = DebiState.REFUSED, debiError = "Debi: Period is locked")
  val company = DebiCompany(connection.companyId, connection.companyName, readOnly = false)

  init {
    every { customerRepository.get(customer.id) } returns customer
  }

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

  private fun send(invoice: Invoice, answer: () -> DebiInvoice): Invoice {
    every { debiConnectionRepository.current() } returns connection
    every { invoiceRepository.lock(invoice.id) } returns invoice
    every { debiClient.save(url, "pbk_1", any()) } answers { answer() }
    return service.send(invoice.id)
  }

  @Test fun `sends times with the customer and stores the number given by Debi`() {
    every { customerRepository.get(customer.id) } returns customer.copy(legalName = "Customer OÜ", businessRegistryCode = "12345678", vatId = "EE123")
    val queued = queuedForDebi.copy(rows = listOf(timeRow, InvoiceRow("INTERN", 0.d, 2.d, 0.d, TIMEENTRY)))
    val sent = queued.copy(debiId = debiInvoice.id, debiNumber = debiInvoice.number, debiState = DebiState.CREATED, debiBilled = 15.d, debiUnpaid = 15.d)

    expect(send(queued) { debiInvoice }).toEqual(sent)

    verify { debiClient.save(url, "pbk_1", DebiInvoiceRequest("tt-1", DebiCustomer("Customer OÜ", "12345678", "EE123", "EE"), invoice.date, invoice.dueDate, EUR,
      "development", project.name, listOf(DebiInvoiceLine("Arendaja, töötund", 3.d, 5.d)))) }
    verify { invoiceRepository.save(sent) }
  }

  @Test fun `sends fixed price hours without a price`() {
    expect(send(fixedPriceInDebi.copy(debiId = null, debiNumber = null, debiState = DebiState.QUEUED, debiBilled = null, debiUnpaid = null)) { debiInvoice.copy(netAmount = 0.d) }).toEqual(fixedPriceInDebi)
    verify { debiClient.save(url, "pbk_1", match { it.lines == listOf(DebiInvoiceLine("Developer, working hour", 3.d, 0.d)) }) }
  }

  @Test fun `keeps the invoice in the queue when Debi is not available`() {
    expect(send(queuedForDebi) { throw DebiException("debi.errors.unavailable", IOException()) }).toEqual(queuedForDebi)
    verify { debiConnectionRepository.setSyncError(connection, "debi.errors.unavailable") }
  }

  @Test fun `refused invoice is not sent again automatically, but can be retried`() {
    expect(send(queuedForDebi) { throw DebiException("Debi: Period is locked", IOException(), refused = true) }).toEqual(refused)
    verify { invoiceRepository.save(refused) }

    sync(refused)
    verify(exactly = 1) { debiClient.save(any(), any(), any()) }

    expect(send(refused) { debiInvoice }).toEqual(sentToDebi)
  }

  @Test fun `does not send again what Debi already has or when turned off`() {
    expect(send(sentToDebi) { debiInvoice }).toEqual(sentToDebi)
    every { debiConnectionRepository.current() } returns connection.copy(enabled = false)
    every { invoiceRepository.lock(queuedForDebi.id) } returns queuedForDebi
    expect(service.send(queuedForDebi.id)).toEqual(queuedForDebi)
    verify(exactly = 0) { debiClient.save(any(), any(), any()); invoiceRepository.save(any()) }
  }

  @Test fun `sync sends the queue with the same key and does not free its times`() {
    every { invoiceRepository.lock(queuedForDebi.id) } returns queuedForDebi
    every { debiClient.save(url, "pbk_1", any()) } returns debiInvoice

    sync(queuedForDebi)

    verify { debiClient.save(url, "pbk_1", match { it.externalId == "tt-1" }) }
    verify { invoiceRepository.save(sentToDebi) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }
  }

  @Test fun `cancels an invoice that Debi has not received`() {
    every { debiConnectionRepository.current() } returns connection
    every { invoiceRepository.lock(queuedForDebi.id) } returnsMany listOf(queuedForDebi, queuedForDebi, refused, sentToDebi)
    every { debiClient.find(url, "pbk_1", DebiInvoiceQuery(setOf("tt-1"), emptySet())) } returnsMany listOf(emptyList(), listOf(debiInvoice))

    service.cancel(queuedForDebi.id)
    expect(assertThrows<IllegalArgumentException> { service.cancel(queuedForDebi.id) }.message).toEqual("debi.errors.alreadyInDebi")
    service.cancel(refused.id)
    expect(assertThrows<IllegalArgumentException> { service.cancel(sentToDebi.id) }.message).toEqual("debi.errors.alreadyInDebi")

    verify(exactly = 2) { invoiceRepository.delete(queuedForDebi.id) }
    verify(exactly = 2) { debiClient.find(any(), any(), any()) }
  }

  @Test fun `sync changes only the number and status of an invoice with hourly rates`() {
    sync(sentToDebi, debiInvoice.copy(id = "6h", number = "A-1", status = PARTLY_PAID, netAmount = 12.d, grossAmount = 12.d, openAmount = 12.d))
    verify { invoiceRepository.save(sentToDebi.copy(debiId = "6h", debiNumber = "A-1", status = Invoice.Status.SENT, debiBilled = 12.d, debiUnpaid = 12.d)) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }
  }

  @Test fun `sync shows whether the invoice is sent and paid`() {
    fun synced(status: DebiInvoice.Status) = slot<Invoice>().also {
      every { invoiceRepository.save(capture(it)) } returns 1
      sync(sentToDebi.copy(debiNumber = "old"), debiInvoice.copy(status = status))
    }.captured.status

    expect(DebiInvoice.Status.entries.associateWith { synced(it) }).toEqual(mapOf(
      DRAFT to Invoice.Status.CREATED, CONFIRMED to Invoice.Status.CREATED, SENT to Invoice.Status.SENT,
      PARTLY_PAID to Invoice.Status.SENT, PAID to Invoice.Status.PAID, CREDITED to Invoice.Status.PAID))
  }

  @Test fun `billed is without credits and unpaid is without VAT`() {
    fun amounts(net: Decimal, gross: Decimal, open: Decimal, creditedNet: Decimal = 0.d, creditedGross: Decimal = 0.d) =
      debiInvoice.copy(netAmount = net, grossAmount = gross, openAmount = open, creditedNetAmount = creditedNet, creditedGrossAmount = creditedGross).let { it.billed to it.unpaid }

    expect(amounts(200.d, 248.d, 248.d)).toEqual(200.d to 200.d)
    expect(amounts(200.d, 248.d, 148.d)).toEqual(200.d to 119.35.d)
    expect(amounts(200.d, 248.d, 124.d, 100.d, 124.d)).toEqual(100.d to 100.d)
    expect(amounts(300.d, 348.d, 248.d, 100.d, 100.d)).toEqual(200.d to 200.d)
    expect(amounts(200.d, 248.d, 0.d, 200.d, 248.d)).toEqual(0.d to 0.d)
    expect(amounts(200.d, 248.d, (-100).d, 200.d, 248.d)).toEqual(0.d to 0.d)
    expect(amounts(200.d, 248.d, 100.d, 200.d, 248.d)).toEqual(0.d to 0.d)
    expect(amounts(0.d, 0.d, 0.d)).toEqual(0.d to 0.d)
  }

  @Test fun `sync reads what is billed and unpaid`() {
    sync(sentToDebi, debiInvoice.copy(status = PARTLY_PAID, openAmount = 6.2.d, creditedNetAmount = 5.d, creditedGrossAmount = 6.2.d))
    verify { invoiceRepository.save(sentToDebi.copy(status = Invoice.Status.SENT, debiBilled = 10.d, debiUnpaid = 5.d)) }

    sync(fixedPriceInDebi, debiInvoice.copy(netAmount = 1000.d, grossAmount = 1240.d, openAmount = 1240.d))
    verify { invoiceRepository.save(fixedPriceInDebi.copy(debiBilled = 1000.d, debiUnpaid = 1000.d)) }
  }

  @Test fun `does not save unchanged invoices`() {
    sync(sentToDebi, debiInvoice)
    verify(exactly = 0) { invoiceRepository.save(any()) }
    verify { debiConnectionRepository.setSynced(connection) }
  }

  @Test fun `frees the times of an invoice deleted in Debi`() {
    sync(sentToDebi)
    verify { invoiceRepository.delete(sentToDebi.id) }
  }

  @Test fun `asks once about a credited invoice`() {
    val credited = sentToDebi.copy(debiState = DebiState.CREDITED, status = Invoice.Status.PAID, debiBilled = 0.d, debiUnpaid = 0.d)
    val kept = credited.copy(debiState = DebiState.KEPT)
    val inDebi = debiInvoice.copy(status = CREDITED, openAmount = 0.d, creditedNetAmount = 15.d, creditedGrossAmount = 18.6.d)

    sync(sentToDebi, inDebi)
    verify(exactly = 1) { invoiceRepository.save(credited) }

    sync(credited, inDebi)
    sync(kept, inDebi)
    verify(exactly = 1) { invoiceRepository.save(any()) }

    sync(credited, debiInvoice)
    verify { invoiceRepository.save(sentToDebi) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }
  }

  @Test fun `answer decides if the times of a credited invoice are billed again`() {
    val credited = sentToDebi.copy(debiState = DebiState.CREDITED)
    every { invoiceRepository.lock(credited.id) } returnsMany listOf(credited, credited, sentToDebi)

    service.resolveCredited(credited.id, billAgain = false)
    verify { invoiceRepository.save(sentToDebi.copy(debiState = DebiState.KEPT)) }
    verify(exactly = 0) { invoiceRepository.delete(any()) }

    service.resolveCredited(credited.id, billAgain = true)
    verify(exactly = 1) { invoiceRepository.delete(credited.id) }

    assertThrows<IllegalArgumentException> { service.resolveCredited(credited.id, billAgain = true) }
  }

  @Test fun `links own invoices by number and amount, never taking back their status`() {
    val own = invoice.copy(status = Invoice.Status.SENT)
    val same = debiInvoice.copy(externalId = null, number = invoice.id.value.toString())
    val linked = own.copy(debiId = same.id, debiNumber = same.number, debiState = DebiState.CREATED, debiBilled = same.netAmount, debiUnpaid = same.netAmount)

    sync(own, same)
    verify { debiClient.find(url, "pbk_1", DebiInvoiceQuery(emptySet(), setOf("2026060101"))) }
    verify { invoiceRepository.save(linked) }

    sync(own, same.copy(netAmount = 16.d))
    sync(own)
    sync(linked, same)
    sync(linked)
    verify(exactly = 1) { invoiceRepository.save(any()) }

    sync(linked, same.copy(status = PAID, netAmount = 16.d, openAmount = 0.d))
    verify { invoiceRepository.save(linked.copy(status = Invoice.Status.PAID, debiBilled = 16.d, debiUnpaid = 0.d)) }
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
