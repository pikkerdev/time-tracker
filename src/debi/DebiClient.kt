package debi

import klite.StatusCode.BadRequest
import klite.StatusCodeException
import klite.Decimal
import klite.d
import klite.http.HttpException
import klite.json.JsonHttpClient
import klite.json.JsonMapper
import klite.json.parse
import java.io.IOException
import java.net.http.HttpClient
import java.time.LocalDate
import java.util.*
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

data class DebiCompany(val companyId: String, val companyName: String, val readOnly: Boolean)

data class DebiCustomer(
  val name: String,
  val regCode: String? = null,
  val vatNumber: String? = null,
  val countryCode: String? = null,
  val address: String? = null,
  val email: String? = null
)

data class DebiInvoiceLine(val description: String, val quantity: Decimal, val unitPrice: Decimal)

data class DebiInvoiceRequest(
  val externalId: String,
  val organization: DebiCustomer,
  val issueDate: LocalDate,
  val dueDate: LocalDate,
  val currency: Currency,
  val notes: String?,
  val project: String,
  val lines: List<DebiInvoiceLine>
)

data class DebiInvoiceQuery(val externalIds: Set<String>, val numbers: Set<String>)

data class DebiInvoice(
  val id: String,
  val externalId: String? = null,
  val number: String,
  val status: Status,
  val netAmount: Decimal,
  val grossAmount: Decimal,
  val openAmount: Decimal,
  val creditedNetAmount: Decimal = 0.d,
  val creditedGrossAmount: Decimal = 0.d
) {
  val billed get() = netAmount - creditedNetAmount
  val unpaid get() = (grossAmount - creditedGrossAmount).let { if (it <= 0.d || openAmount <= 0.d) 0.d else billed * openAmount / it }

  enum class Status { DRAFT, CONFIRMED, SENT, PARTLY_PAID, PAID, CREDITED }
}

class DebiException(message: String, cause: Exception, val refused: Boolean = false): StatusCodeException(BadRequest, message, cause)

class DebiClient(private val http: HttpClient) {
  private val json = JsonMapper()
  private val retryable = setOf(401, 403, 404, 408, 429)

  fun company(url: String, apiKey: String): DebiCompany = call { client(url, apiKey).get("/connection") }

  fun save(url: String, apiKey: String, invoice: DebiInvoiceRequest): DebiInvoice = call { client(url, apiKey).post("", invoice) }

  fun find(url: String, apiKey: String, query: DebiInvoiceQuery): List<DebiInvoice> = call { client(url, apiKey).post("/find", query) }

  private fun client(url: String, apiKey: String) = JsonHttpClient("$url/api/external-invoices", {
    setHeader("Authorization", "Bearer $apiKey").timeout(20.seconds.toJavaDuration())
  }, http = http, json = json)

  private fun <T> call(request: () -> T): T = try {
    request()
  } catch (e: HttpException) {
    throw DebiException(when (e.statusCode.value) {
      401, 403 -> "debi.errors.unauthorized"
      404 -> "debi.errors.notFound"
      else -> "Debi: " + (runCatching { json.parse<Map<String, Any?>>(e.body)["message"] as? String }.getOrNull() ?: e.statusCode.value)
    }, e, refused = e.statusCode.value.let { it in 400..499 && it !in retryable })
  } catch (e: IOException) {
    throw DebiException("debi.errors.unavailable", e)
  }
}
