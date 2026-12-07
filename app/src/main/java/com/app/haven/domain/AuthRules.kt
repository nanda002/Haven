package com.app.haven.domain

val ALLOWED_EMAIL_DOMAINS = listOf("gmail.com", "bu.edu")
private val EMAIL_REGEX = Regex("""^[a-z0-9._%+-]+@(gmail\.com|bu\.edu)$""")


// one "@", something before it, and exactly gmail.com or bu.edu after it
fun isAllowedEmail(email: String): Boolean {
    val e = email.trim().lowercase()
    val local = e.substringBefore('@')
    return EMAIL_REGEX.matches(e) &&
            !local.startsWith('.') && !local.endsWith('.') && ".." !in local
}