package invoices

import app.vatRate
import customers.Customer
import db.Id
import invoices.Invoice.Status.CREATED
import invoices.InvoiceRow.Type.LATE_FEE
import klite.Converter
import klite.Decimal
import klite.d
import klite.jdbc.BaseEntity
import klite.jdbc.JsonColumn
import klite.jdbc.UpdatableEntity
import klite.json.JsonIgnore
import projects.Project
import users.User
import java.time.Instant
import java.time.LocalDate

data class Invoice(
  override val id: InvoiceId,
  val projectId: Id<Project>,
  val date: LocalDate,
  val title: String,
  val description: String,
  val dueDate: LocalDate,
  val revenueMonth: LocalDate,
  @JsonColumn val rows: List<InvoiceRow> = emptyList(),
  val fixedPrice: Boolean = false,
  val status: Status = CREATED,
  val paidAmount: Decimal = 0.d,
  val debiKey: String? = null,
  val debiId: String? = null,
  val debiNumber: String? = null,
  val debiState: DebiState? = null,
  val debiError: String? = null,
  val debiBilled: Decimal? = null,
  val debiUnpaid: Decimal? = null,
  override var updatedAt: Instant? = null,
): BaseEntity<InvoiceId>, UpdatableEntity {
  @JsonIgnore val netAmount get() = rows.netAmount
  @JsonIgnore val taxableAmount get() = rows.filter { it.type != LATE_FEE }.netAmount

  enum class Status {
    CREATED, SENT, PAID
  }

  enum class DebiState {
    QUEUED, REFUSED, CREATED, CREDITED, KEPT
  }
}

data class InvoiceRow(
  val description: String,
  val amount: Decimal,
  val hours: Decimal? = null,
  val rate: Decimal? = null,
  val type: Type = Type.CUSTOM
) {
  enum class Type { CUSTOM, TIMEENTRY, CORRECTION, LATE_FEE }

  init {
    if (hours != null && rate != null) {
      require(hours * rate == amount) {
        "Amount does not match hours and rate"
      }
    }
  }
}

private val List<InvoiceRow>.netAmount get() = fold(0.d) { sum, row -> sum + row.amount }

fun Invoice.totalAmount(vat: Decimal = vatRate): Decimal =
  netAmount + taxableAmount * vat

data class InvoiceView(
  val invoice: Invoice,
  val creatorName: String,
  val customerName: String,
  val projectName: String,
  val vat: Decimal = vatRate,
)

data class InvoiceWithIds(
  val invoice: Invoice,
  val customerId: Id<Customer>,
  val creatorId: Id<User>
)

data class InvoiceDetails(
  val invoice: Invoice,
  val customer: Customer,
  val creator: User,
  val projectName: String,
  val vat: Decimal = vatRate
)

@JvmInline value class InvoiceId(val value: Long) {
  companion object {
    init {
      Converter.use { InvoiceId(it.toLong()) }
    }
  }
}
