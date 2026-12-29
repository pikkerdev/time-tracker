package debi

import customers.Customer
import invoices.Invoice
import invoices.Invoice.Status.*
import invoices.InvoiceRepository
import invoices.InvoiceRow
import invoices.InvoiceRow.Type.CORRECTION
import invoices.InvoiceRow.Type.LATE_FEE
import invoices.InvoiceRow.Type.TIMEENTRY
import klite.Config
import klite.Decimal
import klite.crypto.KeyCipher
import klite.crypto.KeyGenerator
import klite.d
import klite.i18n.Lang
import klite.isProd
import klite.jobs.Job
import klite.logger
import klite.warn
import projects.Project

class DebiService(
  private val connectionRepository: DebiConnectionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val client: DebiClient
) {
  private val log = logger()
  private val cipher by lazy { KeyCipher(KeyGenerator().keyFromSecret(Config["SESSION_SECRET"])) }
  private val DebiConnection.key get() = cipher.decrypt(apiKey)

  fun settings() = DebiSettings(connectionRepository.current(), invoiceRepository.countNotInDebi())

  fun enabled(): DebiConnection? = connectionRepository.current()?.takeIf { it.enabled }

  fun connect(req: DebiConnectionRequest) {
    val url = req.url.trim().trimEnd('/')
    require(url.startsWith("https://") || !Config.isProd && url.startsWith("http://")) { "debi.errors.url" }
    val company = client.company(url, req.apiKey.trim())
    require(!company.readOnly) { "debi.errors.readOnly" }
    val existing = connectionRepository.current()
    require(existing == null || existing.companyId == company.companyId || !invoiceRepository.hasDebiInvoices()) { "debi.errors.otherCompany" }
    val connection = DebiConnection(url, cipher.encrypt(req.apiKey.trim()), company.companyId, company.companyName)
    connectionRepository.save(if (existing != null) connection.copy(id = existing.id) else connection)
    sync()
  }

  fun setEnabled(enabled: Boolean) {
    connectionRepository.setEnabled(connectionRepository.current() ?: throw NoSuchElementException(), enabled)
    if (enabled) sync()
  }

  fun send(connection: DebiConnection, invoice: Invoice, customer: Customer, project: Project): Invoice {
    val rows = invoice.rows.filter { it.amount != 0.d }
    require(rows.isNotEmpty()) { "debi.errors.noAmount" }
    val countryCode = customer.vatId?.trim()?.take(2)?.uppercase()?.takeIf { code -> code.all { it in 'A'..'Z' } }
    val lang = if (countryCode == "EE") "et" else "en"
    return invoice.syncedWith(client.save(connection.url, connection.key, DebiInvoiceRequest(
      invoice.debiKey!!,
      DebiCustomer(customer.legalName ?: customer.name, customer.businessRegistryCode, customer.vatId, countryCode, customer.legalAddress, customer.invoiceEmail?.value),
      invoice.date, invoice.dueDate, project.currency, invoice.description.ifBlank { null }, project.name,
      rows.map { DebiInvoiceLine(it.description(lang), it.hours ?: 1.d, it.rate ?: it.amount, if (it.type == LATE_FEE) DebiInvoiceLine.Type.LATE_FEE else DebiInvoiceLine.Type.SERVICE) }
    )))
  }

  private fun InvoiceRow.description(lang: String) =
    if (type == TIMEENTRY) Lang.translate(lang, "members.roles.$description") + ", " + Lang.translate(lang, "invoices.workingHour") else description

  fun sync() {
    val connection = enabled() ?: return
    val (sent, own) = invoiceRepository.list().partition { it.debiKey != null }
    val found = try {
      client.find(connection.url, connection.key, DebiInvoiceQuery(sent.mapNotNull { it.debiKey }.toSet(), own.map { it.id.value.toString() }.toSet()))
    } catch (e: DebiException) {
      log.warn("Debi sync failed: ${e.message} ${e.cause}")
      return connectionRepository.setSyncError(connection, e.message!!)
    }
    val byKey = found.filter { it.externalId != null }.associateBy { it.externalId }
    val byNumber = found.associateBy { it.number }
    sent.forEach { invoice ->
      val debiInvoice = byKey[invoice.debiKey]
      if (debiInvoice == null || debiInvoice.status == DebiInvoice.Status.CREDITED) invoiceRepository.delete(invoice.id)
      else invoice.saveIfChanged(invoice.syncedWith(debiInvoice))
    }
    own.forEach { invoice ->
      byNumber[invoice.id.value.toString()]?.takeIf { it.netAmount == invoice.netAmount }?.let { invoice.saveIfChanged(invoice.linkedTo(it)) }
    }
    connectionRepository.setSynced(connection)
  }

  private fun Invoice.saveIfChanged(changed: Invoice) {
    if (changed != this) invoiceRepository.save(changed)
  }

  private fun Invoice.syncedWith(debi: DebiInvoice): Invoice {
    val ownRows = rows.filter { it.type != CORRECTION }
    val difference = debi.netAmount - ownRows.fold(0.d) { sum, row -> sum + row.amount }
    return copy(
      debiId = debi.id, debiNumber = debi.number, date = debi.issueDate, dueDate = debi.dueDate ?: dueDate, status = debi.invoiceStatus, paidAmount = debi.paidAmount,
      rows = if (difference == 0.d) ownRows else ownRows + InvoiceRow("Debi", difference, type = CORRECTION)
    )
  }

  private fun Invoice.linkedTo(debi: DebiInvoice) = copy(debiId = debi.id, debiNumber = debi.number,
    status = maxOf(status, debi.invoiceStatus), paidAmount = maxOf(paidAmount, debi.paidAmount))

  private val DebiInvoice.paidAmount get() = grossAmount - openAmount

  private val DebiInvoice.invoiceStatus get() = when (status) {
    DebiInvoice.Status.DRAFT, DebiInvoice.Status.CONFIRMED -> CREATED
    DebiInvoice.Status.SENT, DebiInvoice.Status.PARTLY_PAID -> SENT
    DebiInvoice.Status.PAID, DebiInvoice.Status.CREDITED -> PAID
  }
}

class DebiSyncJob(private val service: DebiService): Job {
  override fun run() = service.sync()
}
