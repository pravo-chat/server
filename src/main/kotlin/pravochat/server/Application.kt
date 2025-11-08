package pravochat.server

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

private val repoFireStore = RepoFireStore(HttpClient(CIO))

fun main() {
    embeddedServer(Netty, port = 8080, module = Application::module).start(wait = true)
}

fun Application.module() {
    routing {
        get("/hello") {
            call.respondText("Hello from Pravochat!", ContentType.Text.Plain)
        }
        get("/firestore/title/text") {
            val text = repoFireStore.fetchTitleText()

            if (text != null) {
                call.respondText(text, ContentType.Text.Plain)
            } else {
                call.respond(
                    status = HttpStatusCode.BadGateway,
                    message = mapOf(
                        "error" to "Поле Text не найдено в ответе Firestore"
                    )
                )
            }
        }
    }
}

