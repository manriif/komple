/**
 * Copyright (C) 2026 Maanrifa Bacar Ali
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package komple.tests

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress

/**
 * Local web server that the test builds download the demo tool from.
 */
internal class TestServer : AutoCloseable {

    private val server = HttpServer.create(InetSocketAddress("localhost", 0), 0)

    /**
     * Content of the files, by name. The server answers 404 for any other name.
     */
    val files = mutableMapOf<String, ByteArray>()

    /**
     * Names of the files that a build asked for, in order.
     */
    val requests = mutableListOf<String>()

    /**
     * Address of the server.
     */
    val url: String
        get() = "http://localhost:${server.address.port}"

    init {
        server.createContext("/") { exchange ->
            val name = exchange.requestURI.path.removePrefix("/")
            val content = files[name]
            val body = content ?: "Not found".encodeToByteArray()

            requests += name
            exchange.sendResponseHeaders(if (content == null) 404 else 200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }

        server.start()
    }

    override fun close() {
        server.stop(0)
    }
}
