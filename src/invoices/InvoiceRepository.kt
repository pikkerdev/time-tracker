package invoices

import db.Id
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
      coalesce(sum(case when $table.fixedPrice then coalesce(entry.hours, 0) else invoiceRow.hours end), 0) as billedHours,
      coalesce(sum(invoiceRow.total), 0) as billedRevenue
      from $table
      left join lateral (
        select sum(hours) as hours from time_entry where time_entry.invoiceId = $table.id
      ) entry on true
      left join lateral (
        select
          coalesce(sum((r->>'hours')::numeric), 0) as hours,
          coalesce(sum((r->>'amount')::numeric), 0) as total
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
        workValue = Decimal("0")
      )
    }.toMap()
}
