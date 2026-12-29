package mcp

import auth.ApiKey
import auth.ApiKeyRepository
import db.Id
import klite.Decimal
import klite.Email
import klite.HttpExchange
import klite.ai.mcp.ServerInfo
import klite.d
import projects.Project
import projects.ProjectRepository
import timeentries.TimeEntry
import timeentries.TimeEntryRepository
import timeentries.TimeEntryRoutes
import users.AuthRole.INTERNAL
import users.User
import users.UserRepository
import java.lang.reflect.InvocationTargetException
import java.time.LocalDate
import klite.ai.mcp.McpRoutes as McpRoutesBase

class McpRoutes(
  private val apiKeyRepository: ApiKeyRepository,
  private val userRepository: UserRepository,
  private val projectRepository: ProjectRepository,
  private val timeEntryRepository: TimeEntryRepository,
  private val timeEntryRoutes: TimeEntryRoutes
): McpRoutesBase(ServerInfo("TimeTracker")) {
  override val tools = listOf(
    ::listProjects to "List projects where the user can log time, with their usual activities",
    ::listTimeEntries to "List the user's own time entries, by default for the last 30 days",
    ::addTimeEntry to "Log time for the user. Date defaults to today, storyIds are StoryTracker story IDs",
    ::updateTimeEntry to "Change the user's own time entry that is not invoiced yet. Omitted fields stay unchanged"
  ).map { (tool, description) -> tool to "$description. userEmail is the email of the person you are talking to, ask if you don't know it" }

  override fun authenticate(exchange: HttpExchange): ApiKey? =
    exchange.header("Authorization")?.removePrefix("Bearer ")?.trim()?.takeIf { it.isNotEmpty() }?.let { apiKeyRepository.byKey(it) }

  override fun handleToolCall(context: Any, params: Map<String, Any?>) =
    try { super.handleToolCall(context, params) }
    catch (e: InvocationTargetException) { throw e.targetException }

  fun listProjects(key: ApiKey, userEmail: Email): List<ListedProject> =
    projectRepository.forMember(teamUser(userEmail).id).map { ListedProject(it.id, it.name, it.customerName, it.activities, it.storyTrackerId) }

  fun listTimeEntries(key: ApiKey, userEmail: Email, projectId: Id<Project>? = null, from: LocalDate? = null, to: LocalDate? = null): List<ListedTimeEntry> {
    val until = to ?: LocalDate.now()
    return timeEntryRoutes.timeEntries(teamUser(userEmail), projectId = projectId, from = from ?: until.minusDays(30), to = until)
      .map { it.entry.toListed(it.projectName) }
  }

  fun addTimeEntry(
    key: ApiKey,
    userEmail: Email,
    projectId: Id<Project>,
    hours: Decimal,
    date: LocalDate = LocalDate.now(),
    activity: String = "Development",
    description: String? = null,
    storyIds: Set<String> = emptySet()
  ): ListedTimeEntry {
    requirePositive(hours)
    return timeEntryRoutes.saveTimeEntry(teamUser(userEmail), TimeEntry(projectId, date = date, hours = hours, activity = activity, description = description, storyIds = storyIds)).toListed()
  }

  fun updateTimeEntry(
    key: ApiKey,
    userEmail: Email,
    id: Id<TimeEntry>,
    hours: Decimal? = null,
    date: LocalDate? = null,
    activity: String? = null,
    description: String? = null,
    storyIds: Set<String>? = null
  ): ListedTimeEntry {
    val user = teamUser(userEmail)
    val entry = timeEntryRepository.get(id)
    require(entry.userId == user.id) { "Time entry belongs to another user" }
    hours?.let { requirePositive(it) }
    return timeEntryRoutes.editTimeEntry(user, id, entry.copy(
      hours = hours ?: entry.hours,
      date = date ?: entry.date,
      activity = activity ?: entry.activity,
      description = description ?: entry.description,
      storyIds = storyIds ?: entry.storyIds
    )).toListed()
  }

  private fun teamUser(email: Email): User {
    val user = userRepository.by(User::email to email)?.takeIf { !it.isCustomer } ?: throw NoSuchElementException("No team member with email $email")
    userRepository.setAppUser(user)
    return if (user.isAdmin) user.copy(authRole = INTERNAL) else user
  }

  private fun requirePositive(hours: Decimal) = require(hours > 0.d) { "Hours must be positive" }

  private fun TimeEntry.toListed(projectName: String? = null) =
    ListedTimeEntry(id, projectId, projectName, date, hours, activity, description, storyIds, invoiceId != null)

  data class ListedProject(val id: Id<Project>, val name: String, val customerName: String?, val activities: Set<String>, val storyTrackerId: Long?)

  data class ListedTimeEntry(
    val id: Id<TimeEntry>, val projectId: Id<Project>, val projectName: String?, val date: LocalDate, val hours: Decimal,
    val activity: String, val description: String?, val storyIds: Set<String>, val invoiced: Boolean
  )
}
