package debi

import db.CrudRepository
import klite.jdbc.nowSec
import klite.jdbc.update
import javax.sql.DataSource

class DebiConnectionRepository(db: DataSource): CrudRepository<DebiConnection>(db, "debi_connection") {
  fun current() = list().firstOrNull()

  fun setEnabled(connection: DebiConnection, enabled: Boolean) {
    db.update(table, mapOf(DebiConnection::enabled to enabled), DebiConnection::id to connection.id)
  }

  fun setSynced(connection: DebiConnection) {
    db.update(table, mapOf(DebiConnection::syncedAt to nowSec(), DebiConnection::syncError to null), DebiConnection::id to connection.id)
  }

  fun setSyncError(connection: DebiConnection, error: String) {
    db.update(table, mapOf(DebiConnection::syncError to error), DebiConnection::id to connection.id)
  }
}
