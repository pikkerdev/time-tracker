package mcp

import ch.tutteli.atrium.api.fluent.en_GB.notToContain
import ch.tutteli.atrium.api.fluent.en_GB.toContain
import ch.tutteli.atrium.api.fluent.en_GB.toContainExactly
import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.admin
import db.TestData.apiKey
import db.TestData.customerUser
import db.TestData.project
import db.TestData.projectMember
import db.TestData.timeEntry
import db.TestData.timeEntryView
import db.TestData.today
import db.TestData.user
import invoices.InvoiceId
import io.mockk.every
import io.mockk.verify
import klite.UnauthorizedException
import klite.ai.mcp.JsonRpcRequest
import klite.ai.mcp.ToolCallResult
import klite.ai.mcp.ToolsListResult
import klite.d
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import timeentries.TimeEntry
import users.User

class McpRoutesTest: BaseMocks() {
  val routes = create<McpRoutes>()

  init {
    every { exchange.header("Authorization") } returns "Bearer ${apiKey.key}"
    listOf(user, admin, customerUser).forEach { every { userRepository.by(User::email to it.email) } returns it }
  }

  private fun call(tool: String, vararg args: Pair<String, Any?>, by: User = user) = routes.rpc(exchange,
    JsonRpcRequest(id = 1, method = "tools/call", params = mapOf("name" to tool, "arguments" to mapOf("userEmail" to by.email.value) + args)))

  private fun text(tool: String, vararg args: Pair<String, Any?>, by: User = user) =
    (call(tool, *args, by = by).result as ToolCallResult).content.first().text

  @Test fun `requires a valid key`() {
    listOf(null, "Bearer ", "Bearer wrong").forEach {
      every { exchange.header("Authorization") } returns it
      assertThrows<UnauthorizedException> { routes.rpc(exchange, JsonRpcRequest(id = 1, method = "tools/list")) }
    }
  }

  @Test fun `every tool requires userEmail`() {
    val tools = (routes.rpc(exchange, JsonRpcRequest(id = 1, method = "tools/list")).result as ToolsListResult).tools
    expect(tools.map { it.name }).toContainExactly("listProjects", "listTimeEntries", "addTimeEntry", "updateTimeEntry")
    tools.forEach { expect(it.inputSchema.required).toContain("userEmail") }
  }

  @Test fun `customers and unknown users have no access`() {
    expect(call("listProjects", by = customerUser).error!!.message).toEqual("No team member with email ${customerUser.email}")
    verify(exactly = 0) { projectRepository.forMember(any()) }
  }

  @Test fun `list projects without financial data`() {
    every { projectRepository.forMember(user.id) } returns listOf(project)
    expect(text("listProjects")).toContain(project.id.toString(), project.name, "Consultancy").notToContain("hourlyRates", "budget", "spent")
  }

  @Test fun `list own time entries of the last 30 days`() {
    every { timeEntryRepository.listView(user.id, null, today.minusDays(30), today) } returns listOf(timeEntryView)
    expect(text("listTimeEntries")).toContain(timeEntry.id.toString(), project.name).notToContain("hourlyRate")
  }

  @Test fun `admin lists only own time entries`() {
    every { timeEntryRepository.listView(admin.id, null, today.minusDays(30), today) } returns listOf(timeEntryView)
    expect(text("listTimeEntries", by = admin)).toContain(timeEntry.id.toString())
  }

  @Test fun `add time entry`() {
    every { projectMemberRepository.find(project.id, user.id) } returns projectMember
    expect(text("addTimeEntry", "projectId" to project.id.toString(), "hours" to 1.5, "date" to "2026-03-03",
      "activity" to "Meeting", "description" to "Planning", "storyIds" to listOf("123"))).toContain("Planning")
    verify {
      userRepository.setAppUser(user)
      timeEntryRepository.save(match { it == TimeEntry(project.id, user.id, date = timeEntry.date, hours = 1.5.d, hourlyRate = 88.d,
        activity = "Meeting", description = "Planning", storyIds = setOf("123"), id = it.id) })
    }
  }

  @Test fun `hours must be positive`() {
    expect(call("addTimeEntry", "projectId" to project.id.toString(), "hours" to -1).error!!.message).toEqual("Hours must be positive")
  }

  @Test fun `update only given fields`() {
    text("updateTimeEntry", "id" to timeEntry.id.toString(), "hours" to 2)
    verify { timeEntryRepository.save(timeEntry.copy(hours = 2.d)) }
  }

  @Test fun `cannot update invoiced entries or entries of others, even as admin`() {
    expect(call("updateTimeEntry", "id" to timeEntry.id.toString(), "hours" to 2, by = admin).error!!.message).toEqual("Time entry belongs to another user")
    every { timeEntryRepository.get(timeEntry.id) } returns timeEntry.copy(invoiceId = InvoiceId(1))
    expect(call("updateTimeEntry", "id" to timeEntry.id.toString(), "hours" to 2).error!!.message).toEqual("Can not edit time entry that is in invoice")
    verify(exactly = 0) { timeEntryRepository.save(any()) }
  }
}
