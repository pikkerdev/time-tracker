package auth

import db.CrudRepository
import javax.sql.DataSource

class ApiKeyRepository(db: DataSource): CrudRepository<ApiKey>(db, "api_keys") {
  fun byKey(key: String) = by(ApiKey::key to key)
}
