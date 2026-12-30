package debi

import customers.CustomerRepository
import invoices.Invoice
import invoices.Invoice.DebiState.*
import invoices.InvoiceId
import invoices.InvoiceRepository
import invoices.InvoiceRow
import klite.Config
import klite.Decimal
import klite.crypto.KeyCipher
import klite.crypto.KeyGenerator
import klite.d
import klite.i18n.Lang
import klite.isProd
import klite.jdbc.Transaction
import klite.jobs.Job
import klite.logger
import klite.warn
import projects.ProjectRepository

class DebiService(
  private val connectionRepository: DebiConnectionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val customerRepository: CustomerRepository,
  private val projectRepository: ProjectRepository,
  private val client: DebiClient
) {
  private val log = logger()
  private val unsent = setOf(QUEUED, REFUSED)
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

  fun send(id: InvoiceId): Invoice {
    Transaction.current()?.commit()
    val connection = enabled()
    val invoice = invoiceRepository.lock(id)
    if (connection == null || invoice.debiState !in unsent) return invoice
    return try {
      invoice.syncedWith(client.save(connection.url, connection.key, invoice.toRequest()))
    } catch (e: DebiException) {
      if (!e.refused) connectionRepository.setSyncError(connection, e.message!!)
      invoice.copy(debiState = if (e.refused) REFUSED else QUEUED, debiError = e.message.takeIf { e.refused })
    }.also { invoiceRepository.save(it) }
  }

  private fun Invoice.toRequest(): DebiInvoiceRequest {
    val project = projectRepository.get(projectId)
    val customer = customerRepository.get(project.customerId)
    val countryCode = customer.vatId?.trim()?.take(2)?.uppercase()?.takeIf { code -> code.all { it in 'A'..'Z' } }
    val lang = if (countryCode == "EE") "et" else "en"
    return DebiInvoiceRequest(
      debiKey!!,
      DebiCustomer(customer.legalName ?: customer.name, customer.businessRegistryCode, customer.vatId, countryCode, customer.legalAddress, customer.invoiceEmail?.value),
      date, dueDate, project.currency, description.ifBlank { null }, project.name,
      rows.filter { fixedPrice || it.amount != 0.d }.map { DebiInvoiceLine(it.description(lang), it.hours!!, it.rate!!) }
    )
  }

  private fun InvoiceRow.description(lang: String) =
    Lang.translate(lang, "members.roles.$description") + ", " + Lang.translate(lang, "invoices.workingHour")

  fun cancel(id: InvoiceId) {
    val invoice = invoiceRepository.lock(id)
    require(invoice.debiState == REFUSED || invoice.debiState == QUEUED && !isInDebi(invoice)) { "debi.errors.alreadyInDebi" }
    invoiceRepository.delete(id)
  }

  private fun isInDebi(invoice: Invoice) = connectionRepository.current()!!.let {
    client.find(it.url, it.key, DebiInvoiceQuery(setOf(invoice.debiKey!!), emptySet())).isNotEmpty()
  }

  fun resolveCredited(id: InvoiceId, billAgain: Boolean) {
    val invoice = invoiceRepository.lock(id)
    require(invoice.debiState == CREDITED) { "debi.errors.notCredited" }
    if (billAgain) invoiceRepository.delete(id)
    else invoiceRepository.save(invoice.copy(debiState = KEPT))
  }

  fun sync() {
    val connection = enabled() ?: return
    val invoices = invoiceRepository.list()
    val received = invoices.filter { it.debiKey != null && it.debiId != null }
    val own = invoices.filter { it.debiKey == null }
    val found = try {
      client.find(connection.url, connection.key, DebiInvoiceQuery(received.mapNotNull { it.debiKey }.toSet(), own.map { it.ownNumber }.toSet()))
    } catch (e: DebiException) {
      log.warn("Debi sync failed: ${e.message} ${e.cause}")
      return connectionRepository.setSyncError(connection, e.message!!)
    }
    val byKey = found.filter { it.externalId != null }.associateBy { it.externalId }
    val byNumber = found.associateBy { it.number }
    received.forEach { invoice ->
      byKey[invoice.debiKey]?.let { invoice.saveIfChanged(invoice.syncedWith(it)) } ?: invoiceRepository.delete(invoice.id)
    }
    own.forEach { invoice ->
      byNumber[invoice.ownNumber]?.takeIf { it.id == invoice.debiId || it.netAmount == invoice.netAmount }
        ?.let { invoice.saveIfChanged(invoice.linkedTo(it).copy(status = maxOf(invoice.status, it.invoiceStatus))) }
    }
    connectionRepository.setSynced(connection)
    invoices.filter { it.debiState == QUEUED }.forEach { send(it.id) }
  }

  private val Invoice.ownNumber get() = debiNumber ?: id.value.toString()

  private fun Invoice.saveIfChanged(changed: Invoice) {
    if (changed != this) invoiceRepository.save(changed)
  }

  private fun Invoice.linkedTo(debi: DebiInvoice) = copy(debiId = debi.id, debiNumber = debi.number, debiState = CREATED, debiError = null, debiBilled = debi.billed, debiUnpaid = debi.unpaid)

  private fun Invoice.syncedWith(debi: DebiInvoice) = linkedTo(debi).copy(
    status = debi.invoiceStatus,
    debiState = if (debi.status != DebiInvoice.Status.CREDITED) CREATED else if (debiState == KEPT) KEPT else CREDITED
  )

  private val DebiInvoice.invoiceStatus get() = when (status) {
    DebiInvoice.Status.DRAFT, DebiInvoice.Status.CONFIRMED -> Invoice.Status.CREATED
    DebiInvoice.Status.SENT, DebiInvoice.Status.PARTLY_PAID -> Invoice.Status.SENT
    DebiInvoice.Status.PAID, DebiInvoice.Status.CREDITED -> Invoice.Status.PAID
  }
}

class DebiSyncJob(private val service: DebiService): Job {
  override fun run() = service.sync()
}
