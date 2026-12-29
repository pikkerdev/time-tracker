package debi

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import com.sun.net.httpserver.HttpServer
import db.TestData.debiInvoice
import klite.d
import klite.http.httpClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import projects.EUR
import java.net.InetSocketAddress

class DebiClientTest {
  private var status = 200
  private var response = ""
  private val requests = mutableListOf<String>()
  private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0).apply {
    createContext("/") {
      requests += "${it.requestMethod} ${it.requestURI} ${it.requestHeaders.getFirst("Authorization")} ${it.requestBody.readBytes().decodeToString()}".trim()
      val body = response.toByteArray()
      it.sendResponseHeaders(status, body.size.toLong())
      it.responseBody.write(body)
      it.close()
    }
    start()
  }
  private val url = "http://localhost:${server.address.port}"
  private val client = DebiClient(httpClient())

  @AfterEach fun stop() = server.stop(0)

  @Test fun `checks the key and finds invoices`() {
    response = """{"companyId": "3g", "companyName": "Pikker", "readOnly": false}"""
    expect(client.company(url, "pbk_1")).toEqual(DebiCompany("3g", "Pikker", false))

    response = """[{"id": "5h", "externalId": "tt-1", "number": "20260601000", "status": "DRAFT", "issueDate": "2026-06-01", "dueDate": "2026-06-14",
      "netAmount": 15.00, "grossAmount": 18.60, "openAmount": 18.60}]"""
    expect(client.find(url, "pbk_1", DebiInvoiceQuery(setOf("tt-1"), emptySet()))).toEqual(listOf(debiInvoice))

    expect(requests).toEqual(mutableListOf(
      "GET /api/external-invoices/connection Bearer pbk_1",
      """POST /api/external-invoices/find Bearer pbk_1 {"externalIds":["tt-1"],"numbers":[]}"""))
  }

  @Test fun `sends the type of each line`() {
    response = """{"id": "5h", "externalId": "tt-1", "number": "20260601000", "status": "DRAFT", "issueDate": "2026-06-01", "dueDate": "2026-06-14",
      "netAmount": 15.00, "grossAmount": 18.60, "openAmount": 18.60}"""
    val lines = listOf(DebiInvoiceLine("License", 1.d, 20.d), DebiInvoiceLine("Viivis", 1.d, 10.d, DebiInvoiceLine.Type.LATE_FEE))
    val request = DebiInvoiceRequest("tt-1", DebiCustomer("Customer"), debiInvoice.issueDate, debiInvoice.issueDate, EUR, null, "Project1", lines)

    expect(client.save(url, "pbk_1", request)).toEqual(debiInvoice)
    expect(requests.single().substringAfter("\"lines\":")).toEqual(
      """[{"description":"License","quantity":1,"unitPrice":20,"type":"SERVICE"},{"description":"Viivis","quantity":1,"unitPrice":10,"type":"LATE_FEE"}]}""")
  }

  @Test fun `translates errors`() {
    fun error(code: Int, body: String = "{}"): String? {
      status = code
      response = body
      return assertThrows<DebiException> { client.company(url, "pbk_1") }.message
    }
    expect(error(401)).toEqual("debi.errors.unauthorized")
    expect(error(404)).toEqual("debi.errors.notFound")
    expect(error(400, """{"message": "Period is locked"}""")).toEqual("Debi: Period is locked")
    expect(error(400, """{"message": "No active out-of-scope VAT code"}""")).toEqual("Debi: No active out-of-scope VAT code")
    expect(error(502, "<html>")).toEqual("Debi: 502")
    server.stop(0)
    expect(error(200)).toEqual("debi.errors.unavailable")
  }
}
