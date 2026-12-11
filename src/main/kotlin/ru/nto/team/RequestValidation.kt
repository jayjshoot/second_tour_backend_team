
package ru.nto.team

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

object RequestValidation {

    private val dateFormatter = DateTimeFormatter
        .ofPattern("uuuu-MM-dd'T'HH:mm:ss", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    data class NormalizedRequest(
        val fullName: String,
        val phone: String,
        val organization: String?,
        val purpose: String,
        val validFrom: LocalDateTime,
        val validTo: LocalDateTime
    )

    data class NormalizedDecision(
        val status: RequestStatus,
        val comment: String?
    )

    fun validateCreate(
        body: CreateRequestBody,
        now: LocalDateTime
    ): NormalizedRequest {
        val errors = linkedMapOf<String, String>()

        val fullName = body.fullName?.trim().orEmpty()
        val phone = body.phone?.trim().orEmpty()
        val organization = body.organization
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        val purpose = body.purpose?.trim().orEmpty()

        if (fullName.length !in 5..150) {
            errors["fullName"] =
                "Full name must contain 5 to 150 characters"
        }

        if (!phone.matches(Regex("\\+7[0-9]{10}"))) {
            errors["phone"] =
                "Phone must have format +7 followed by 10 digits"
        }

        if (organization != null && organization.length > 150) {
            errors["organization"] =
                "Organization must not exceed 150 characters"
        }

        if (purpose.length !in 5..200) {
            errors["purpose"] =
                "Purpose must contain 5 to 200 characters"
        }

        val validFrom = parseDate(body.validFrom)
        val validTo = parseDate(body.validTo)

        if (validFrom == null) {
            errors["validFrom"] = "Invalid date format"
        } else if (validFrom.isBefore(now)) {
            errors["validFrom"] = "Start must not be in the past"
        }

        if (validTo == null) {
            errors["validTo"] = "Invalid date format"
        }

        if (validFrom != null && validTo != null) {
            if (!validTo.isAfter(validFrom)) {
                errors["validTo"] = "End must be after start"
            } else if (
                validFrom.toLocalDate() != validTo.toLocalDate()
            ) {
                errors["validTo"] = "Dates must be on the same day"
            }
        }

        if (errors.isNotEmpty()) {
            throw ValidationException(errors)
        }

        return NormalizedRequest(
            fullName = fullName,
            phone = phone,
            organization = organization,
            purpose = purpose,
            validFrom = validFrom!!,
            validTo = validTo!!
        )
    }

    fun validateDecision(
        body: DecisionBody
    ): NormalizedDecision {
        val errors = linkedMapOf<String, String>()

        val statusText = body.status?.trim().orEmpty()
        val commentText = body.comment?.trim()

        val status = when (statusText) {
            "APPROVED" -> RequestStatus.APPROVED
            "REJECTED" -> RequestStatus.REJECTED
            else -> null
        }

        if (status == null) {
            errors["status"] =
                "Status must be APPROVED or REJECTED"
        }

        val comment = if (status == RequestStatus.REJECTED) {
            commentText?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

        if (
            status == RequestStatus.REJECTED &&
            (comment == null || comment.length > 500)
        ) {
            errors["comment"] =
                "Comment must contain 1 to 500 characters"
        }

        if (errors.isNotEmpty()) {
            throw ValidationException(errors)
        }

        return NormalizedDecision(
            status = status!!,
            comment = comment
        )
    }

    private fun parseDate(value: String?): LocalDateTime? {
        if (value == null) return null

        return try {
            LocalDateTime.parse(value.trim(), dateFormatter)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

class ValidationException(
    val errors: Map<String, String>
) : RuntimeException("Validation failed")
