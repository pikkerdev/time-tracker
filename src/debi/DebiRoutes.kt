package debi

import auth.Access
import klite.annotations.GET
import klite.annotations.POST
import users.AuthRole.ADMIN

@Access(ADMIN)
class DebiRoutes(private val service: DebiService) {
  @GET fun settings() = service.settings()

  @POST fun connect(req: DebiConnectionRequest): DebiSettings {
    service.connect(req)
    return service.settings()
  }

  @POST("/enabled") fun setEnabled(enabled: Boolean): DebiSettings {
    service.setEnabled(enabled)
    return service.settings()
  }

  @POST("/sync") fun sync(): DebiSettings {
    service.sync()
    return service.settings()
  }
}
