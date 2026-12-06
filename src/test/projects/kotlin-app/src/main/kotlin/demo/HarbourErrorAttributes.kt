package demo

import org.springframework.boot.web.error.ErrorAttributeOptions
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes
import org.springframework.stereotype.Component
import org.springframework.web.context.request.WebRequest

/** Every error body names the service, so the harbour dashboard can tell which backend failed. */
@Component
class HarbourErrorAttributes : DefaultErrorAttributes() {

    override fun getErrorAttributes(request: WebRequest, options: ErrorAttributeOptions): MutableMap<String, Any> {
        val attributes = super.getErrorAttributes(request, options)
        attributes["service"] = "harbour"
        return attributes
    }
}
