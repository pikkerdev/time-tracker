package invoices

import app.vatRate
import db.Id
import invoices.Invoice.DebiState.CREDITED
import invoices.Invoice.DebiState.QUEUED
import invoices.Invoice.DebiState.REFUSED
import invoices.Invoice.Status
import klite.Decimal
import klite.jdbc.*
import klite.notNullValues
import projects.MonthlyStats
import projects.Project
import java.sql.ResultSet
import java.time.LocalDate
import javax.sql.DataSource

class InvoiceRepository(db: DataSource): BaseCrudRepository<Invoice, InvoiceId>(db, "invoices") {
  private val viewFrom = "$table join projects p on projectId = p.id join users u on createdBy = u.id join customers c on p.customerid = c.id"
  private val withCustomer = "$table i join projects p on i.projectId = p.id join users u on i.createdBy = u.id join customers c on p.customerid = c.id"
  override val defaultOrder = "order by invoices.id desc"

  companion object {
    const val withoutPrice = "(invoices.fixedPrice and invoices.debiKey is not null and invoices.status <> 'PAID' and coalesce(invoices.debiBilled, 0) = 0)"
    const val notBilled = "(invoiceId is null or exists (select from invoices where invoices.id = invoiceId and $withoutPrice))"
  }

  fun nextId(date: LocalDate) = InvoiceId(
    date.year * 1000000L + date.monthValue * 10000L + date.dayOfMonth * 100L +
      (list(Invoice::date to date).firstOrNull()?.id?.value?.mod(100) ?: 0) + 1
  )

  fun getWithIds(id: InvoiceId): InvoiceWithIds =
    db.select(withCustomer, "i.id" eq id) {
      InvoiceWithIds(mapper(), Id(getLong("c.id")), Id(getLong("u.id")))
    }.first()

  fun listView(projectId: Id<Project>?, showPaid: Boolean = false) =
    db.select(viewFrom, notNullValues(
      Invoice::projectId eq projectId,
      if (!showPaid) "invoices.status" neq Status.PAID else null
    ) + (Invoice::debiKey to null), suffix = defaultOrder) { viewMapper() }

  fun listDebiAttention() = db.select(viewFrom, Invoice::debiState to listOf(QUEUED, REFUSED, CREDITED), suffix = defaultOrder) { viewMapper() }

  fun lock(id: InvoiceId): Invoice = db.select(table, Invoice::id eq id, suffix = "for update") { mapper() }.first()

  private fun ResultSet.viewMapper() =
    InvoiceView(
      mapper(),
      "${getString("u.firstname")} ${getString("u.lastname")}",
      getString("c.name"),
      getString("p.name")
    )

  fun hasDebiInvoices() = count(sql("debiKey is not null")) > 0

  fun countNotInDebi() = count(Invoice::status neq Status.PAID, Invoice::debiId to null).toInt()

  fun delete(id: InvoiceId): Boolean {
    return if (db.delete(table, Invoice::id eq id) == 1) true else throw NoSuchElementException()
  }

  private fun update(id: InvoiceId, values: ValueMap): Boolean {
    return if (db.update(table, values, Invoice::id eq id) == 1) true else throw NoSuchElementException()
  }

  fun setStatus(id: InvoiceId, status: Status): Boolean =
    update(id, mapOf(Invoice::status to status))

  fun setPaidAmount(id: InvoiceId, paidAmount: Decimal): Boolean =
    update(id, mapOf(Invoice::paidAmount to paidAmount))

  fun setPayment(id: InvoiceId, paidAmount: Decimal, status: Status): Boolean =
    update(id, mapOf(Invoice::paidAmount to paidAmount, Invoice::status to status))

  fun statsForProject(
    projectId: Id<Project>,
  ): Map<LocalDate, MonthlyStats> =
    db.query(
      """select
      coalesce($table.revenueMonth, date_trunc('month', $table.date)::date) as month,
      coalesce(sum(case when $withoutPrice then 0 when $table.fixedPrice then coalesce(entry.hours, 0) else invoiceRow.hours end), 0) as billedHours,
      coalesce(sum(coalesce($table.debiBilled, invoiceRow.total)), 0) as billedRevenue,
      coalesce(sum(case
        when $table.status = 'PAID' then 0
        when $table.debiKey is not null then coalesce($table.debiUnpaid, invoiceRow.total)
        else least($table.debiUnpaid, invoiceRow.total - coalesce(round(invoiceRow.total * $table.paidAmount / nullif(invoiceRow.total + invoiceRow.taxable * $vatRate, 0), 2), 0))
      end), 0) as unpaidRevenue
      from $table
      left join lateral (
        select sum(hours) as hours from time_entry where time_entry.invoiceId = $table.id
      ) entry on true
      left join lateral (
        select
          coalesce(sum((r->>'hours')::numeric), 0) as hours,
          coalesce(sum((r->>'amount')::numeric), 0) as total,
          coalesce(sum((r->>'amount')::numeric) filter (where r->>'type' is distinct from 'LATE_FEE'), 0) as taxable
        from jsonb_array_elements($table.rows) r
      ) invoiceRow on true""".trimIndent(),
      Invoice::projectId eq projectId,
      suffix = "group by month order by month"
    ) {
      getLocalDate("month") to MonthlyStats(
        billedHours = Decimal(getString("billedHours")),
        unbilledHours = Decimal("0"),
        billedRevenue = Decimal(getString("billedRevenue")),
        unbilledRevenue = Decimal("0"),
        workValue = Decimal("0"),
        unpaidRevenue = Decimal(getString("unpaidRevenue"))
      )
    }.toMap()
}
