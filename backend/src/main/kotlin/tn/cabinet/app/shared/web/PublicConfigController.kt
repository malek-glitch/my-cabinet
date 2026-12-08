package tn.cabinet.app.shared.web

import io.swagger.v3.oas.annotations.security.SecurityRequirements
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import tn.cabinet.app.settings.SettingsService
import tn.cabinet.app.shared.config.AppProperties

data class PublicConfig(
    val appName: String,
    /** Client-visible runtime settings (see Setting), typed. */
    val settings: Map<String, Any>,
)

/** What the frontend needs before anyone signs in. Runtime values, so one build serves every environment. */
@RestController
@RequestMapping("/api/v1/public")
@Tag(name = "Public")
@SecurityRequirements
class PublicConfigController(
    private val props: AppProperties,
    private val settings: SettingsService,
) {
    @GetMapping("/config")
    fun config() = PublicConfig(appName = props.name, settings = settings.clientVisible())
}
