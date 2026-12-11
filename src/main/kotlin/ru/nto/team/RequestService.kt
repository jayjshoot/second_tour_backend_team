
package ru.nto.team

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Service
class RequestService(
    private val staffRepository: StaffRepository,
    private val requestRepository: PassRequestRepository,
    private val clock: Clock
) {

    @Transactional(readOnly = true)
    fun list(code: String, status: String?): List<RequestListDto> {
        val staff = findStaff(code)

        val requests = if (status == null) {
            requestRepository.findAllByHost_IdOrderByValidFromAscIdAsc(staff.id)
        } else {
            val parsedStatus = RequestStatus.entries
                .firstOrNull { it.name == status }
                ?: throw ApiException(400, "Invalid status")

            requestRepository.findAllByHost_IdAndStatusOrderByValidFromAscIdAsc(
                staff.id,
                parsedStatus
            )
        }

        return requests.map {
            RequestListDto(
                id = it.id,
                fullName = it.fullName,
                validFrom = it.validFrom,
                validTo = it.validTo,
                status = it.status
            )
        }
    }

    @Transactional(readOnly = true)
    fun details(code: String, id: Long): RequestDetailsDto {
        val staff = findStaff(code)
        val request = findOwnedRequest(staff.id, id)
        return request.toDetailsDto()
    }

    @Transactional
    fun create(
        code: String,
        body: CreateRequestBody
    ): RequestDetailsDto {
        val staff = findStaff(code)
        val now = LocalDateTime.now(clock)

        val data = RequestValidation.validateCreate(body, now)

        val duplicate = requestRepository
            .existsByHost_IdAndPhoneAndStatusInAndValidFromLessThanAndValidToGreaterThan(
                hostId = staff.id,
                phone = data.phone,
                statuses = listOf(
                    RequestStatus.PENDING,
                    RequestStatus.APPROVED
                ),
                newValidTo = data.validTo,
                newValidFrom = data.validFrom
            )

        if (duplicate) {
            throw ApiException(409, "Duplicate request")
        }

        val timestamp = now.truncatedTo(ChronoUnit.SECONDS)

        val request = PassRequest(
            host = staff,
            fullName = data.fullName,
            phone = data.phone,
            organization = data.organization,
            purpose = data.purpose,
            validFrom = data.validFrom,
            validTo = data.validTo,
            status = RequestStatus.PENDING,
            comment = null,
            createdAt = timestamp,
            updatedAt = timestamp
        )

        return requestRepository.save(request).toDetailsDto()
    }

    @Transactional
    fun cancel(code: String, id: Long): RequestDetailsDto {
        val staff = findStaff(code)
        val request = findOwnedRequest(staff.id, id)

        if (request.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }

        request.status = RequestStatus.CANCELLED
        request.updatedAt = LocalDateTime.now(clock)
            .truncatedTo(ChronoUnit.SECONDS)

        return requestRepository.save(request).toDetailsDto()
    }

    @Transactional
    fun decide(
        id: Long,
        body: DecisionBody
    ): RequestDetailsDto {
        val request = requestRepository.findById(id)
            .orElseThrow { ApiException(404, "Request not found") }

        val decision = RequestValidation.validateDecision(body)

        if (request.status != RequestStatus.PENDING) {
            throw ApiException(409, "Invalid status transition")
        }

        request.status = decision.status
        request.comment = decision.comment
        request.updatedAt = LocalDateTime.now(clock)
            .truncatedTo(ChronoUnit.SECONDS)

        return requestRepository.save(request).toDetailsDto()
    }

    private fun findStaff(code: String): Staff {
        if (!code.matches(Regex("[A-Za-z0-9]{4}"))) {
            throw ApiException(400, "Invalid code format")
        }

        return staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")
    }

    private fun findOwnedRequest(
        staffId: Long,
        requestId: Long
    ): PassRequest {
        val request = requestRepository.findById(requestId)
            .orElseThrow { ApiException(404, "Request not found") }

        if (request.host.id != staffId) {
            throw ApiException(404, "Request not found")
        }

        return request
    }

    private fun PassRequest.toDetailsDto() = RequestDetailsDto(
        id = id,
        fullName = fullName,
        phone = phone,
        organization = organization,
        purpose = purpose,
        validFrom = validFrom,
        validTo = validTo,
        status = status,
        comment = comment,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

