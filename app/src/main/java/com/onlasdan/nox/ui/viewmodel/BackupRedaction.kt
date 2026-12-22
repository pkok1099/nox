package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.error.UserErrorSpec

private const val REDACTED = "[redacted]"
private const val MAX_DETAIL_LENGTH = 512

/**
 * Credential key words that make an assignment secret. The surrounding
 * assignment pattern allows prefixes and suffixes, so snake_case keys and
 * camelCase variants such as `access_token`, `clientSecret` or `apiKey` are
 * covered while an ordinary mention of the word without `:`/`=` is not.
 */
private const val SECRET_KEY_WORDS =
    "password|passphrase|token|secret|api[_-]?key|access[_-]?key|private[_-]?key|" +
        "signing[_-]?key|encryption[_-]?key"

private val JSON_INPUT_PATTERN = Regex("""(?is)\bjson input:\s*.*""")
private val JSON_BODY_PATTERN = Regex("""(?s)\{.*""")
private val URL_PATTERN = Regex("""(?i)\b[a-z][a-z0-9+.-]*://[^\s"'<>]+""")
private val AUTHORIZATION_PATTERN = Regex("""(?i)\b(?:proxy-)?authorization\s*[:=][^\n]*""")
private val SECRET_ASSIGNMENT_PATTERN =
    Regex("""(?i)\b([A-Za-z0-9_.-]*(?:$SECRET_KEY_WORDS)[A-Za-z0-9_.-]*)\s*[:=][^\n]*""")
private val BASIC_OR_BEARER_PATTERN = Regex("""(?i)\b(basic|bearer)\s+[A-Za-z0-9+/=._~-]+""")
private val FILE_PATH_PATTERN = Regex("""(?<![\w:/])/(?:[A-Za-z0-9._-]+/)+[A-Za-z0-9._-]+""")
private val UNKNOWN_HOST_PATTERN = Regex("""(?i)(unknownhostexception:\s*)[^\s]+""")
private val CONNECT_HOST_PATTERN =
    Regex("""(?i)((?:failed to connect to|connect to|unable to resolve host)\s+)[^\s]+""")
private val HOST_FIELD_PATTERN = Regex("""(?i)\b(host|server|endpoint)\s*[=:]\s*[^\n,;]+""")
private val HOSTNAME_PATTERN = Regex("""(?i)\bhost\s+[A-Za-z0-9-]+(?:\.[A-Za-z0-9-]+)+""")

/**
 * Returns [detail] with backup/WebDAV secrets removed for diagnostics.
 *
 * Raw exception messages may contain server URLs, credentials, file paths or a
 * snippet of the backup JSON (kotlinx.serialization appends `JSON input`). The
 * sanitizer keeps the useful failure shape and class names while replacing
 * those values, then bounds the retained length.
 */
internal fun redactBackupDetail(detail: String?): String? {
    if (detail.isNullOrEmpty()) {
        return detail
    }
    val withoutBody = redactBodyAndUrls(detail)
    val withoutSecrets = redactSecrets(withoutBody)
    return redactPathsAndHosts(withoutSecrets).take(MAX_DETAIL_LENGTH)
}

/** Removes a serialization input snippet, URLs and authorization headers. */
private fun redactBodyAndUrls(detail: String): String {
    var redacted = detail
    redacted = JSON_INPUT_PATTERN.replace(redacted, "JSON input: $REDACTED")
    redacted = JSON_BODY_PATTERN.replace(redacted, REDACTED)
    redacted = URL_PATTERN.replace(redacted, REDACTED)
    redacted = AUTHORIZATION_PATTERN.replace(redacted, "authorization=$REDACTED")
    return redacted
}

/** Removes password-like assignments, bearer credentials and file paths. */
private fun redactSecrets(detail: String): String {
    var redacted = detail
    redacted =
        SECRET_ASSIGNMENT_PATTERN.replace(redacted) { match ->
            "${match.groupValues[1]}=$REDACTED"
        }
    redacted =
        BASIC_OR_BEARER_PATTERN.replace(redacted) { match ->
            "${match.groupValues[1]} $REDACTED"
        }
    redacted = FILE_PATH_PATTERN.replace(redacted, REDACTED)
    return redacted
}

/** Removes server/host values left in connection failure messages. */
private fun redactPathsAndHosts(detail: String): String {
    var redacted = detail
    redacted =
        UNKNOWN_HOST_PATTERN.replace(redacted) { match ->
            "${match.groupValues[1]}$REDACTED"
        }
    redacted =
        CONNECT_HOST_PATTERN.replace(redacted) { match ->
            "${match.groupValues[1]}$REDACTED"
        }
    redacted =
        HOST_FIELD_PATTERN.replace(redacted) { match ->
            "${match.groupValues[1]}=$REDACTED"
        }
    redacted = HOSTNAME_PATTERN.replace(redacted, "host $REDACTED")
    return redacted
}

/** Returns a copy of [spec] whose technical detail is safe to retain. */
internal fun redactBackupSpec(spec: UserErrorSpec): UserErrorSpec =
    spec.copy(technicalDetail = redactBackupDetail(spec.technicalDetail))
