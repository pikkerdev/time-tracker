package debi

import db.Entity
import db.Id
import klite.json.JsonIgnore
import java.time.Instant

data class DebiConnection(
  val url: String,
  @JsonIgnore val apiKey: String,
  val companyId: String,
  val companyName: String,
  val enabled: Boolean = true,
  val syncedAt: Instant? = null,
  val syncError: String? = null,
  override val id: Id<DebiConnection> = Id()
): Entity<DebiConnection>

data class DebiConnectionRequest(val url: String, val apiKey: String)

data class DebiSettings(val connection: DebiConnection? = null, val unlinkedInvoices: Int = 0)
