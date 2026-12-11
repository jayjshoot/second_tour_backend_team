
package ru.nto.team

import org.springframework.stereotype.Service

@Service
class StaffService(
    private val staffRepository: StaffRepository
) {
    fun profile(code: String): ProfileDto {
        if (!code.matches(Regex("[A-Za-z0-9]{4}"))) {
            throw ApiException(400, "Invalid code format")
        }

        val staff = staffRepository.findByCode(code)
            ?: throw ApiException(401, "Unauthorized")

        return ProfileDto(name = staff.fullName)
    }
}
