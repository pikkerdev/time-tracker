package auth

import db.Entity
import db.Id
import klite.jdbc.nowSec
import java.time.Instant

data class ApiKey(
  val key: String,
  val name: String = "MCP",
  val createdAt: Instant = nowSec(),
  override val id: Id<ApiKey> = Id()
): Entity<ApiKey>
