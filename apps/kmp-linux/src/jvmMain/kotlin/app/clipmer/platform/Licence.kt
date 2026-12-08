package app.clipmer.platform

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Port of linux/license.js.
 *
 * `crypto.verify(null, …)` in Node means "let the key decide the algorithm",
 * and this key's SPKI carries OID 1.3.101.112 — Ed25519. The JDK has supported
 * Ed25519 natively since 15 (JEP 339), so this needs no third-party crypto and
 * verifies signatures issued by the existing licence server unchanged. Keys
 * already in the field keep working.
 *
 * Note for the multiplatform question: this file needs no expect/actual, and
 * would not on a Windows or macOS JVM target either — it is the same JDK
 * everywhere. Only a Kotlin/Native target would need a platform split. That is
 * a small illustration of the wider point: on JVM targets KMP's sharing
 * machinery is not doing much work, because the JVM was already the portable
 * layer.
 */
object Licence {

    private const val PUBLIC_KEY_B64 =
        "MCowBQYDK2VwAyEA69a/YPkxmusXvWL6UakqP3Js85rkfI0Lt2yb1qidfLw="

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    data class Result(
        val valid: Boolean,
        val email: String = "",
        val features: List<String> = emptyList(),
    )

    /**
     * Mirrors `validateLicenseKey`: base64 -> JSON {payload, signature}, verify
     * the signature over the payload bytes, then parse the payload.
     *
     * Every failure collapses to `valid = false`, same as the JS `catch {}`. A
     * malformed key and a forged key are not distinguished on purpose — telling
     * them apart tells an attacker which part they got right.
     */
    fun validate(key: String): Result = runCatching {
        val raw = String(Base64.getDecoder().decode(key.trim()), Charsets.UTF_8)
        val envelope = json.parseToJsonElement(raw).jsonObject
        val payload = envelope["payload"]!!.jsonPrimitive.content
        val signature = Base64.getDecoder().decode(envelope["signature"]!!.jsonPrimitive.content)

        val keyFactory = KeyFactory.getInstance("Ed25519")
        val publicKey = keyFactory.generatePublic(
            X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY_B64))
        )

        val verifier = Signature.getInstance("Ed25519")
        verifier.initVerify(publicKey)
        verifier.update(payload.toByteArray(Charsets.UTF_8))
        if (!verifier.verify(signature)) return Result(valid = false)

        val data = json.parseToJsonElement(payload).jsonObject
        Result(
            valid = true,
            email = data["email"]?.jsonPrimitive?.content ?: "",
            features = data["features"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList(),
        )
    }.getOrElse { Result(valid = false) }

    fun isPro(storedKey: String): Boolean {
        if (storedKey.isBlank()) return false
        val r = validate(storedKey)
        return r.valid && "pro" in r.features
    }
}
