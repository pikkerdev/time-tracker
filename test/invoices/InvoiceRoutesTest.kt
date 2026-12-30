package invoices

import ch.tutteli.atrium.api.fluent.en_GB.notToEqualNull
import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.fluent.en_GB.toThrow
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.Id
import db.TestData.customer
import db.TestData.debiConnection
import db.TestData.fixedPriceInvoice
import db.TestData.fixedPriceRow
import db.TestData.invoice
import db.TestData.invoiceCreateRequest
import db.TestData.invoiceDetails
import db.TestData.invoiceRow
import db.TestData.invoiceView
import db.TestData.invoiceWithIds
import db.TestData.lateFeeRow
import db.TestData.project
import db.TestData.sentToDebi
import db.TestData.timeEntry
import db.TestData.timeEntry2
import db.TestData.user
import debi.DebiService
import invoices.Invoice.DebiState.QUEUED
import invoices.Invoice.Status.*
import invoices.InvoiceRow.Type.TIMEENTRY
import io.mockk.every
import io.mockk.slot
import io.mockk.verify
import io.mockk.mockk
import io.mockk.verifyOrder
import io.mockk.verifySequence
import klite.d
import org.junit.jupiter.api.Test


class InvoiceRoutesTest: BaseMocks() {
  val routes = create<InvoiceRoutes>()

  @Test fun get() {
    every { invoiceRepository.listView(null, false) } returns listOf(invoiceView)

    expect(routes.get(null, null)).toEqual(listOf(invoiceView))

    verify { invoiceRepository.listView(null, false) }
  }

  @Test fun `get with showPaid`() {
    every { invoiceRepository.listView(null, true) } returns listOf(invoiceView)

    expect(routes.get(null, true)).toEqual(listOf(invoiceView))

    verify { invoiceRepository.listView(null, true) }
  }

  @Test fun getDetails() {
    every { invoiceRepository.getWithIds(invoice.id) } returns invoiceWithIds
    every { customerRepository.get(customer.id) } returns customer
    every { userRepository.get(user.id) } returns user
    every { projectRepository.get(project.id) } returns project
    expect(routes.getDetails(invoice.id)).toEqual(invoiceDetails)

    verify {
      invoiceRepository.getWithIds(invoice.id)
      customerRepository.get(customer.id)
      userRepository.get(user.id)
      projectRepository.get(project.id)
    }
  }

  @Test fun `getDetails hides zero amount rows`() {
    val zeroRow = invoiceRow.copy(amount = 0.d, rate = 0.d)
    every { invoiceRepository.getWithIds(invoice.id) } returns invoiceWithIds.copy(invoice = invoice.copy(rows = listOf(zeroRow, invoiceRow)))
    every { customerRepository.get(customer.id) } returns customer
    every { userRepository.get(user.id) } returns user
    every { projectRepository.get(project.id) } returns project
    expect(routes.getDetails(invoice.id).invoice.rows).toEqual(listOf(invoiceRow))
  }

  @Test fun create() {
    val timeEntryIds = listOf(timeEntry.id, timeEntry2.id)
    val invoiceToSave = invoice.copy()

    every { timeEntryRepository.listByIds(timeEntryIds) } returns listOf(timeEntry, timeEntry2)

    val result = routes.create(invoiceCreateRequest)
    expect(result).toEqual(invoiceToSave)

    val differentProjectIdEntry = (timeEntry.copy(projectId = Id()))
    every { timeEntryRepository.listByIds(timeEntryIds) } returns listOf(timeEntry2, differentProjectIdEntry)
    expect { routes.create(invoiceCreateRequest.copy(timeEntryIds = listOf(differentProjectIdEntry.id, timeEntry2.id))) }.toThrow<IllegalArgumentException>()

    verify {
      timeEntryRepository.listByIds(timeEntryIds)
      invoiceRepository.nextId(invoice.date)
      invoiceRepository.save(invoiceToSave)
      timeEntryRepository.updateInvoiceId(timeEntryIds, invoice.id)
    }
  }

  private fun createInDebi(request: InvoiceCreateRequest, vararg timeRows: InvoiceRow): Invoice {
    val debiService = mockk<DebiService>()
    val routes = InvoiceRoutes(invoiceRepository, customerRepository, projectRepository, timeEntryRepository, userRepository, debiService)
    val saved = slot<Invoice>()
    every { timeEntryRepository.listByIds(request.timeEntryIds) } returns listOf(timeEntry, timeEntry2)
    every { timeEntryRepository.initialRows(request.timeEntryIds) } returns timeRows.toList()
    every { debiService.enabled() } returns debiConnection
    every { invoiceRepository.save(capture(saved)) } returns 1
    every { debiService.send(invoice.id) } returns sentToDebi

    expect(routes.create(request)).toEqual(sentToDebi)

    verifyOrder {
      invoiceRepository.save(saved.captured)
      timeEntryRepository.updateInvoiceId(request.timeEntryIds, invoice.id)
      debiService.send(invoice.id)
    }
    expect(saved.captured.debiKey).notToEqualNull()
    return saved.captured.copy(debiKey = null)
  }

  private val timeRow = invoiceRow.copy(type = TIMEENTRY)

  @Test fun `queues only times for Debi when it is enabled`() {
    expect(createInDebi(invoiceCreateRequest.copy(rows = listOf(lateFeeRow)), timeRow)).toEqual(invoice.copy(rows = listOf(timeRow), debiState = QUEUED))
  }

  @Test fun `queues fixed price hours for Debi without a price`() {
    expect(createInDebi(invoiceCreateRequest.copy(rows = emptyList(), fixedPrice = true), timeRow))
      .toEqual(invoice.copy(rows = listOf(timeRow.copy(amount = 0.d, rate = 0.d)), fixedPrice = true, debiState = QUEUED))
  }

  @Test fun `does not send times without a rate to Debi`() {
    expect { createInDebi(invoiceCreateRequest, timeRow.copy(amount = 0.d, rate = 0.d)) }.toThrow<IllegalArgumentException>()
    verify(exactly = 0) { invoiceRepository.save(any()) }
  }

  @Test fun `invoices created in Debi can not be changed here`() {
    every { invoiceRepository.get(sentToDebi.id) } returns sentToDebi
    val request = InvoiceUpdateRequest(sentToDebi.id, invoice.date, invoice.title, invoice.description, invoice.dueDate, invoice.revenueMonth, invoice.rows)

    expect { routes.update(sentToDebi.id, request) }.toThrow<IllegalArgumentException>()
    expect { routes.delete(sentToDebi.id) }.toThrow<IllegalArgumentException>()
    expect { routes.setStatus(sentToDebi.id, SENT) }.toThrow<IllegalArgumentException>()
    expect { routes.setPaidAmount(sentToDebi.id, 1.d) }.toThrow<IllegalArgumentException>()
  }

  @Test fun `create fixed price invoice`() {
    val timeEntryIds = listOf(timeEntry.id, timeEntry2.id)
    val request = invoiceCreateRequest.copy(rows = listOf(fixedPriceRow), fixedPrice = true)

    every { timeEntryRepository.listByIds(timeEntryIds) } returns listOf(timeEntry, timeEntry2)

    expect(routes.create(request)).toEqual(fixedPriceInvoice)

    verify {
      timeEntryRepository.listByIds(timeEntryIds)
      invoiceRepository.nextId(invoice.date)
      invoiceRepository.save(fixedPriceInvoice)
      timeEntryRepository.updateInvoiceId(timeEntryIds, invoice.id)
    }
    verify(exactly = 0) { timeEntryRepository.initialRows(any()) }
  }

  @Test fun `create keeps zero amount time entry rows`() {
    val timeEntryIds = listOf(timeEntry.id, timeEntry2.id)
    val zeroRow = invoiceRow.copy(amount = 0.d, rate = 0.d)
    every { timeEntryRepository.listByIds(timeEntryIds) } returns listOf(timeEntry, timeEntry2)
    every { timeEntryRepository.initialRows(timeEntryIds) } returns listOf(zeroRow)

    expect(routes.create(invoiceCreateRequest).rows).toEqual(invoiceCreateRequest.rows + zeroRow)

    verify { timeEntryRepository.updateInvoiceId(timeEntryIds, invoice.id) }
  }

  @Test fun `create fixed price invoice without positive amount throws`() {
    val timeEntryIds = listOf(timeEntry.id, timeEntry2.id)
    every { timeEntryRepository.listByIds(timeEntryIds) } returns listOf(timeEntry, timeEntry2)

    expect { routes.create(invoiceCreateRequest.copy(rows = listOf(fixedPriceRow.copy(amount = 0.d)), fixedPrice = true)) }
      .toThrow<IllegalArgumentException>()
  }

  @Test fun delete() {
    every { invoiceRepository.delete(invoice.id) } returns true

    expect(routes.delete(invoice.id)).toEqual(true)

    verify {
      invoiceRepository.delete(invoice.id)
    }
  }

  @Test fun update() {
    val request = InvoiceUpdateRequest(
      invoice.id,
      invoice.date.plusDays(1),
      "Updated title",
      "Updated description",
      invoice.dueDate.plusDays(1),
      invoice.revenueMonth.plusMonths(1),
      invoice.rows
    )
    val updated = invoice.copy(
      date = request.date,
      title = request.title,
      description = request.description,
      dueDate = request.dueDate,
      revenueMonth = request.revenueMonth,
      rows = request.rows
    )

    expect(routes.update(invoice.id, request)).toEqual(updated)

    verify { invoiceRepository.get(invoice.id); invoiceRepository.save(updated) }
  }

  @Test fun `update does not remove time entry rows`() {
    every { timeEntryRepository.invoiceRows(invoice.id) } returns listOf(invoiceRow)
    val request = InvoiceUpdateRequest(invoice.id, invoice.date, invoice.title, invoice.description, invoice.dueDate, invoice.revenueMonth, emptyList())

    expect { routes.update(invoice.id, request) }.toThrow<IllegalArgumentException>()
  }

  @Test fun `update fixed price invoice does not check time entry rows`() {
    val request = InvoiceUpdateRequest(invoice.id, invoice.date, invoice.title, invoice.description, invoice.dueDate, invoice.revenueMonth, listOf(fixedPriceRow.copy(amount = 2000.d)))
    val updated = fixedPriceInvoice.copy(rows = request.rows)
    every { invoiceRepository.get(invoice.id) } returns fixedPriceInvoice

    expect(routes.update(invoice.id, request)).toEqual(updated)

    verify { invoiceRepository.get(invoice.id); invoiceRepository.save(updated) }
    verify(exactly = 0) { timeEntryRepository.invoiceRows(any()) }
  }

  @Test fun setStatus() {
    routes.setStatus(invoice.id, CREATED)
    routes.setStatus(invoice.id, SENT)
    routes.setStatus(invoice.id, PAID)

    verifySequence {
      invoiceRepository.get(invoice.id)
      invoiceRepository.setStatus(invoice.id, CREATED)
      invoiceRepository.get(invoice.id)
      invoiceRepository.setStatus(invoice.id, SENT)
      invoiceRepository.get(invoice.id)
      invoiceRepository.setPayment(invoice.id, invoice.totalAmount(), PAID)
    }

    every { invoiceRepository.setStatus(invoice.id, SENT) } returns true

    expect(routes.setStatus(invoice.id, SENT)).toEqual(true)
  }

  @Test fun `set paid amount`() {
    val paidInvoice = invoice.copy(paidAmount = 5.d)
    every { invoiceRepository.get(invoice.id) } returnsMany listOf(invoice, paidInvoice)
    every { invoiceRepository.setPaidAmount(invoice.id, 5.d) } returns true

    expect(routes.setPaidAmount(invoice.id, 5.d)).toEqual(paidInvoice)

    verify {
      invoiceRepository.setPaidAmount(invoice.id, 5.d)
      invoiceRepository.get(invoice.id)
    }
  }

  @Test fun `set paid amount to full marks invoice as paid`() {
    val total = invoice.totalAmount()
    val paidInvoice = invoice.copy(status = PAID, paidAmount = total)
    every { invoiceRepository.get(invoice.id) } returnsMany listOf(invoice, paidInvoice)
    every { invoiceRepository.setPayment(invoice.id, total, PAID) } returns true

    expect(routes.setPaidAmount(invoice.id, total)).toEqual(paidInvoice)

    verify { invoiceRepository.setPayment(invoice.id, total, PAID) }
  }

  @Test fun `set partial paid amount on paid invoice reverts status to sent`() {
    val paidInvoice = invoice.copy(status = PAID, paidAmount = invoice.totalAmount())
    val partiallyPaidInvoice = paidInvoice.copy(status = SENT, paidAmount = 5.d)
    every { invoiceRepository.get(invoice.id) } returnsMany listOf(paidInvoice, partiallyPaidInvoice)
    every { invoiceRepository.setPayment(invoice.id, 5.d, SENT) } returns true

    expect(routes.setPaidAmount(invoice.id, 5.d)).toEqual(partiallyPaidInvoice)

    verify { invoiceRepository.setPayment(invoice.id, 5.d, SENT) }
  }

  @Test fun `set negative paid amount throws`() {
    expect { routes.setPaidAmount(invoice.id, (-1).d) }.toThrow<IllegalArgumentException>()
  }

  @Test fun `set paid amount above total throws`() {
    expect { routes.setPaidAmount(invoice.id, invoice.totalAmount() + 1.d) }.toThrow<IllegalArgumentException>()
  }
}
