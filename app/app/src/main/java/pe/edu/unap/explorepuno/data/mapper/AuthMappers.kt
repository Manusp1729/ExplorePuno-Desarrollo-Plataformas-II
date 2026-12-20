package pe.edu.unap.explorepuno.data.mapper

import pe.edu.unap.explorepuno.core.network.ApiException
import pe.edu.unap.explorepuno.data.auth.remote.UserDto
import pe.edu.unap.explorepuno.domain.model.Role
import pe.edu.unap.explorepuno.domain.model.User

fun UserDto.toDomain(): User = User(
    id = id ?: throw ApiException.InvalidResponse(),
    name = name ?: throw ApiException.InvalidResponse(),
    email = email ?: throw ApiException.InvalidResponse(),
    role = Role.from(role),
    mustChangePassword = mustChangePassword ?: false,
)
