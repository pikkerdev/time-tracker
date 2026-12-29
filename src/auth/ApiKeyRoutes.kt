package auth

import klite.annotations.GET
import klite.annotations.POST
import users.AuthRole.ADMIN
import java.util.UUID

@Access(ADMIN)
class ApiKeyRoutes(private val apiKeyRepository: ApiKeyRepository) {
  @GET fun list() = apiKeyRepository.list()

  @POST fun create(): ApiKey =
    list().firstOrNull() ?: ApiKey("tt-${UUID.randomUUID()}").also { apiKeyRepository.save(it) }
}
