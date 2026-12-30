package db

import auth.ApiKey
import customers.Customer
import db.Status.DELETED
import debi.DebiConnection
import debi.DebiInvoice
import invoices.*
import invoices.Invoice.DebiState
import invoices.InvoiceRow.Type.LATE_FEE
import klite.Email
import klite.d
import projects.*
import projects.ProjectMember.Role.DEVELOPER
import timeentries.TimeEntry
import timeentries.TimeEntryView
import users.AuthRole.*
import users.User
import java.time.LocalDate
import java.time.ZoneOffset.UTC

/** Immutable domain object samples for unit tests */
object TestData {
  val today = LocalDate.now()
  val yesterday = today.minusDays(1)
  val twoDaysAgo = today.minusDays(2)

  val date = LocalDate.of(2026, 3, 3)
  val now = date.atStartOfDay().toInstant(UTC)

  val admin = User("Admin", "Admin", Email("admin@test.ee"), authRole = ADMIN , createdAt = now)
  val user = User("User", "User", Email("user@test.ee"), authRole = EXTERNAL, createdAt = now)
  val customerUser = User("Customer", "Customer", Email("customer@test.ee"), authRole = CUSTOMER, createdAt = now)

  val apiKey = ApiKey("tt-test-key", createdAt = now)

  val customer = Customer("Customer1")
  val customer2 = Customer("Customer2", status = DELETED)
  val project = Project(customer.id, "Project1", hourlyRates = mapOf(DEVELOPER to 88.d), budget = 1000.d, customerName = customer.name)
  val project2 = Project(customer.id, "Project2", hourlyRates = mapOf(DEVELOPER to 44.d), customerName = customer.name)
  val project3 = Project(customer.id, "Project3", hourlyRates = mapOf(DEVELOPER to 44.d), customerName = customer.name, status = DELETED)
  val projectStats = mapOf(LocalDate.of(2026, 6, 1) to MonthlyStats(10.d, 20.d, 30.d, 40.d, 50.d, 5.d))
  val projectStats2 = mapOf(LocalDate.of(2026, 6, 1) to MonthlyStats(20.d, 40.d, 60.d, 80.d, 100.d, 5.d))
  val projectView = ProjectView(project, projectStats2)
  val projectMember = ProjectMember(project.id, user.id, DEVELOPER, createdAt = now)
  val projectMember2 = ProjectMember(project2.id, user.id, DEVELOPER, createdAt = now)
  val projectMemberUser = ProjectMemberUser(projectMember, user)
  val invoiceRow = InvoiceRow(description = "Invoice row", hours = 3.d, rate = 5.d, amount = 15.d )
  val fixedPriceRow = InvoiceRow(description = "Fixed price", amount = 1000.d)
  val lateFeeRow = InvoiceRow(description = "Late fee", amount = 10.d, type = LATE_FEE)
  val invoice = Invoice(InvoiceId(2026060101), project.id, LocalDate.of(2026, 6, 1),"Invoice 1", description = "development", dueDate = LocalDate.of(2026, 6, 14), revenueMonth = LocalDate.of(2026, 5, 1), rows = listOf(invoiceRow))
  val fixedPriceInvoice = invoice.copy(rows = listOf(fixedPriceRow), fixedPrice = true)
  val debiConnection = DebiConnection("https://debi.ee", "encrypted", "3g", "Pikker")
  val debiInvoice = DebiInvoice("5h", "tt-1", "20260601000", DebiInvoice.Status.DRAFT, 15.d, 18.6.d, 18.6.d)
  val sentToDebi = invoice.copy(id = InvoiceId(2026060102), debiKey = "tt-1", debiId = debiInvoice.id, debiNumber = debiInvoice.number, debiState = DebiState.CREATED, debiBilled = debiInvoice.netAmount, debiUnpaid = debiInvoice.netAmount)
  val queuedForDebi = sentToDebi.copy(debiId = null, debiNumber = null, debiState = DebiState.QUEUED, debiBilled = null, debiUnpaid = null)
  val timeEntry = TimeEntry(project.id, user.id, invoiceId = null, date, 7.5.d, hourlyRate = 88.d, DEVELOPER, )
  val timeEntry2 = TimeEntry(project.id, user.id, hours = 4.d, hourlyRate = 60.d, role = DEVELOPER)
  val timeEntry3 = TimeEntry(project3.id, user.id, hours = 4.5.d, hourlyRate = 60.d, role = DEVELOPER)
  val timeEntryView = TimeEntryView(timeEntry, customer.name, project.name, user.name)
  val invoiceCreateRequest = InvoiceCreateRequest(LocalDate.of(2026, 6, 1), listOf(timeEntry.id, timeEntry2.id),"Invoice 1", description= "development", dueDate = LocalDate.of(2026, 6, 14), revenueMonth = LocalDate.of(2026, 5, 1), rows = listOf(invoiceRow))
  val invoiceView = InvoiceView(invoice, user.name, customer.name, project.name)
  val invoiceWithIds = InvoiceWithIds(invoice, customer.id, user.id)
  val invoiceDetails = InvoiceDetails(invoice, customer, user, project.name, 0.24.d)
}
