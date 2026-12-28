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
package komple.tool.zig.signature

import java.io.File
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.HexFormat

private const val ALGORITHM = "Ed25519"
private const val HASHED_FILE = "ED"
private const val TRUSTED_COMMENT = "trusted comment: "

/**
 * What the JDK expects before the 32 bytes of an Ed25519 key.
 */
private val EncodedKeyStart = HexFormat.of().parseHex("302a300506032b6570032100")

/**
 * Returns these bytes without the algorithm, in 2 bytes, and the identifier of the key, in 8 bytes.
 */
private fun ByteArray.withoutHeader(): ByteArray = copyOfRange(10, size)

/**
 * Returns whether [signature] is the one of [content] by the owner of this key.
 */
private fun PublicKey.verify(content: ByteArray, signature: ByteArray): Boolean =
    Signature.getInstance(ALGORITHM).run {
        initVerify(this@verify)
        update(content)
        verify(signature)
    }

/**
 * Checks this file with the [signature](https://jedisct1.github.io/minisign/#signature-format) that
 * minisign wrote into [signatureFile], and returns the comment that the signature also covers.
 *
 * It fails when the owner of [publicKey] did not sign this file.
 */
internal fun File.verifySignature(signatureFile: File, publicKey: String): String {
    val (_, fileLine, commentLine, commentSignatureLine) = signatureFile.readLines()
    val decoder = Base64.getDecoder()
    val signature = decoder.decode(fileLine)

    check(signature.decodeToString(0, 2) == HASHED_FILE) { "The signature is of an unknown kind" }

    val encodedKey = EncodedKeyStart + decoder.decode(publicKey).withoutHeader()
    val key = KeyFactory.getInstance(ALGORITHM).generatePublic(X509EncodedKeySpec(encodedKey))

    val digest = Blake2b()
    forEachBlock(digest::update)

    val fileSignature = signature.withoutHeader()
    check(key.verify(digest.digest(), fileSignature)) { "The signature is not the one of $name" }

    val comment = commentLine.removePrefix(TRUSTED_COMMENT)
    val commentSignature = decoder.decode(commentSignatureLine)

    check(key.verify(fileSignature + comment.toByteArray(), commentSignature)) {
        "The signature does not cover the comment: $comment"
    }

    return comment
}
