import auth.AccessChecker
import auth.ApiKeyRoutes
import auth.AuthUserProvider
import auth.EmailAuthRoutes
import auth.Public
import customers.CustomerRoutes
import db.initDB
import debi.DebiRoutes
import debi.DebiSyncJob
import e2e.E2eAuthRoutes
import invoices.InvoiceRoutes
import klite.*
import klite.annotations.annotated
import klite.email.FakeEmailSender
import klite.email.SmtpEmailSender
import klite.http.httpClient
import klite.jdbc.RequestTransactionHandler
import klite.jobs.JobRunner
import klite.json.JsonBody
import klite.oauth.AuthRoutes
import klite.oauth.GoogleOAuthClient
import klite.oauth.OAuthRoutes
import klite.oauth.OAuthUserProvider
import mcp.McpRoutes
import projects.ProjectRoutes
import timeentries.TimeEntryRoutes
import users.UserRoutes
import java.nio.file.Path
import javax.sql.DataSource
import kotlin.io.path.exists
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

fun main() {
  if (!Config.isProd) Config.useEnvFile()

  Server(
    sessionStore = CookieSessionStore(cookie = Cookie("S", "", httpOnly = true, secure = Config.isProd, maxAge = 365.days)),
    httpExchangeCreator = ::XForwardedHttpExchange
  ).apply {
    initDB()

    register(httpClient())

    use<JsonBody>()
    use<RequestTransactionHandler>()

    val assetsPath = Path.of("ui/build")
    val indexExists = assetsPath.resolve("index.html").exists()
    assets("/", AssetsHandler(assetsPath, useIndexForUnknownPaths = indexExists))

    register(if (Config.isProd) SmtpEmailSender::class else FakeEmailSender::class)

    use(JobRunner(registry.require<DataSource>(), requestIdGenerator).apply {
      schedule(registry.require<DebiSyncJob>(), 5.minutes, delay = 1.minutes)
    })

    context("/oauth") {
      register<OAuthUserProvider>(AuthUserProvider::class)
      register<GoogleOAuthClient>()
      annotated<OAuthRoutes>()
    }

    context("/api") {
      post("/js-error") { logger("js-error").error(rawBody) }

      before<AccessChecker>()

      annotated<ProjectRoutes>("/projects")
      annotated<TimeEntryRoutes>("/timeentries")
      annotated<CustomerRoutes>("/customers")
      annotated<UserRoutes>("/users")
      annotated<InvoiceRoutes>("/invoices")
      annotated<ApiKeyRoutes>("/api-keys")
      annotated<DebiRoutes>("/debi")
      annotated<AuthRoutes>(annotations = listOf(Public()))
      annotated<EmailAuthRoutes>("/auth", listOf(Public()))
      if (Config.optional("E2E_AUTH") == "true") annotated<E2eAuthRoutes>("/e2e/login")
    }

    context("/mcp") {
      useOnly<JsonBody>()
      annotated<McpRoutes>()
    }

    start()
  }
}
