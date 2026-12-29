package debi

import ch.tutteli.atrium.api.fluent.en_GB.notToEqualNull
import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.verbs.expect
import db.DBTest
import db.TestData.debiConnection
import org.junit.jupiter.api.Test

class DebiConnectionRepositoryTest: DBTest() {
  val repository = DebiConnectionRepository(db)

  @Test fun `save and update`() {
    expect(repository.current()).toEqual(null)

    repository.save(debiConnection)
    expect(repository.current()).toEqual(debiConnection)

    repository.setSyncError(debiConnection, "error")
    repository.setEnabled(debiConnection, false)
    expect(repository.current()).toEqual(debiConnection.copy(enabled = false, syncError = "error"))

    repository.setSynced(debiConnection)
    expect(repository.current()!!.syncError).toEqual(null)
    expect(repository.current()!!.syncedAt).notToEqualNull()
  }
}
