package auth

import ch.tutteli.atrium.api.fluent.en_GB.toEqual
import ch.tutteli.atrium.api.fluent.en_GB.toStartWith
import ch.tutteli.atrium.api.verbs.expect
import db.BaseMocks
import db.TestData.apiKey
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.Test
import users.AuthRole.ADMIN
import kotlin.reflect.full.findAnnotation

class ApiKeyRoutesTest: BaseMocks() {
  val routes = create<ApiKeyRoutes>()

  @Test fun `only for admins`() {
    expect(ApiKeyRoutes::class.findAnnotation<Access>()!!.authRoles.toList()).toEqual(listOf(ADMIN))
  }

  @Test fun `creates the first key`() {
    every { apiKeyRepository.list() } returns emptyList()
    val created = routes.create()
    expect(created.key).toStartWith("tt-")
    verify { apiKeyRepository.save(created) }
  }

  @Test fun `returns the existing key`() {
    every { apiKeyRepository.list() } returns listOf(apiKey)
    expect(routes.list()).toEqual(listOf(apiKey))
    expect(routes.create()).toEqual(apiKey)
    verify(exactly = 0) { apiKeyRepository.save(any()) }
  }
}
