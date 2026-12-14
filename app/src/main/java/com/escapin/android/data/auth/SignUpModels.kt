package com.escapin.android.data.auth

import java.text.Normalizer

/** Sign-up form data, username status and username rules */

data class SignUpRequest(
    val username: String,
    val email: String,
    val password: String,
    val firstName: String?,
    val lastName: String?,
    val newsletter: Boolean,
)

/** Result of the username availability check */
sealed interface UsernameStatus {
    data object Idle : UsernameStatus

    data object Checking : UsernameStatus

    data object Available : UsernameStatus

    data object Taken : UsernameStatus
}

/** Username rules (format, input validation) and suggestion generation */
object UsernameRules {
    const val MinLength = 3
    const val MaxLength = 20

    private val Accents = Regex("\\p{Mn}+")
    private val Forbidden = Regex("[^a-z0-9._]")

    fun sanitize(raw: String): String {
        return raw
            .removeAccents()
            .lowercase()
            .replace(Forbidden, "")
            .take(MaxLength)
    }

    fun isValid(username: String): Boolean {
        return username.length in MinLength..MaxLength && username == sanitize(username)
    }

    fun suggest(firstName: String, lastName: String, email: String, limit: Int = 4): List<String> {
        val first = firstName.slug()
        val last = lastName.slug()
        val mail = sanitize(email.substringBefore('@').substringBefore('+'))
        val base = first.ifEmpty { mail }.ifEmpty { last }
        if (base.isEmpty()) return emptyList()

        val readable = buildList {
            if (first.isNotEmpty() && last.isNotEmpty()) {
                add("$first.$last")
                add("$first$last")
                add("${first.first()}$last")
                add("${first}_$last")
            }
            if (first.isNotEmpty()) add(first)
            if (mail.isNotEmpty()) add(mail)
        }.filter(::isValid).distinct()

        val number = Math.floorMod("$first|$last|$email".hashCode(), 90) + 10
        val numeric = "${base.take(MaxLength - 2)}$number"

        return (readable.take(limit - 1) + numeric).filter(::isValid).distinct().take(limit)
    }

    private fun String.removeAccents(): String {
        return Normalizer
            .normalize(this, Normalizer.Form.NFD)
            .replace(Accents, "")
    }

    private fun String.slug(): String {
        return removeAccents()
            .lowercase()
            .filter { it in 'a'..'z' || it in '0'..'9' }
    }
}
