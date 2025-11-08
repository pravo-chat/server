package pravochat.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.withCharset
import kotlin.text.Charsets
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing

private val defaultRepo: FireStoreRepository = RepoFireStore(HttpClient(CIO))

fun main() {
    embeddedServer(Netty, port = 8080) {
        module()
    }.start(wait = true)
}

fun Application.module(repo: FireStoreRepository = defaultRepo) {
    routing {
        get("/hello") {
            call.respondText("Hello from Pravochat!", ContentType.Text.Plain)
        }
        get("/firestore/title/text") {
            val text = repo.fetchTitleText()

            if (text != null) {
                call.respondText(text, ContentType.Text.Plain)
            } else {
                call.respondText(
                    status = HttpStatusCode.BadGateway,
                    text = """{"error":"Поле Text не найдено в ответе Firestore"}""",
                    contentType = ContentType.Application.Json.withCharset(Charsets.UTF_8)
                )
            }
        }
    }
}

