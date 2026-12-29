package auth

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.DBTest
import db.TestData.apiKey
import org.junit.jupiter.api.Test

class ApiKeyRepositoryTest: DBTest() {
  val repository = ApiKeyRepository(db)

  @Test fun `save & load by key`() {
    repository.save(apiKey)
    expect(repository.byKey(apiKey.key)).toEqual(apiKey)
    expect(repository.byKey("other")).toEqual(null)
  }
}
