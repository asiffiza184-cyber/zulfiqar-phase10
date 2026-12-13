package com.zulfiqaresports.app.domain

/** Normalizes and validates player identity at the domain boundary, not only in UI forms. */
data class ValidatedPlayerInput(
    val name: String,
    val phone: String,
    val freeFireUid: String
)

object PlayerInputValidator {
    fun validate(rawName: String, rawPhone: String, rawUid: String): ValidatedPlayerInput {
        val name = rawName.trim().replace(Regex("\\s+"), " ")
        val phone = rawPhone.trim().replace(Regex("[\\s()-]"), "")
        val uid = rawUid.trim()

        require(name.length in 2..60) {
            "Player name 2 se 60 characters ka hona chahiye."
        }
        require(phone.matches(Regex("^\\+?[0-9]{7,15}$"))) {
            "Mobile number mein 7 se 15 digits honi chahiye."
        }
        require(uid.matches(Regex("^[0-9]{5,20}$"))) {
            "Free Fire UID 5 se 20 digits ka hona chahiye."
        }

        return ValidatedPlayerInput(name, phone, uid)
    }
}
