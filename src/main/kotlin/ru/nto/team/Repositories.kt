

package ru.nto.team

import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDateTime

interface StaffRepository : JpaRepository<Staff, Long> {
    fun findByCode(code: String): Staff?
}

interface PassRequestRepository : JpaRepository<PassRequest, Long> {

    fun findAllByHost_IdOrderByValidFromAscIdAsc(
        hostId: Long
    ): List<PassRequest>

    fun findAllByHost_IdAndStatusOrderByValidFromAscIdAsc(
        hostId: Long,
        status: RequestStatus
    ): List<PassRequest>

    fun existsByHost_IdAndPhoneAndStatusInAndValidFromLessThanAndValidToGreaterThan(
        hostId: Long,
        phone: String,
        statuses: Collection<RequestStatus>,
        newValidTo: LocalDateTime,
        newValidFrom: LocalDateTime
    ): Boolean
}
