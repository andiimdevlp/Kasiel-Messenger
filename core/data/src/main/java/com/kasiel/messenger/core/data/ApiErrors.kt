package com.kasiel.messenger.core.data

import retrofit2.HttpException
import java.io.IOException

class InvalidCodeException : Exception("Código inválido. Confira os 6 dígitos.")

class ExpiredCodeException : Exception("Código expirado. Peça um novo.")

class NetworkException : Exception("Sem conexão com o servidor.")

class ServerException(status: Int) : Exception("Servidor indisponível ($status).")

class ValidationException(message: String) : Exception(message)

internal fun Throwable.toFriendlyError(): Throwable = when (this) {
    is HttpException -> when (code()) {
        401 -> InvalidCodeException()
        404, 410 -> ExpiredCodeException()
        422 -> ValidationException("Dados inválidos. Confira e tente de novo.")
        else -> ServerException(code())
    }

    is IOException -> NetworkException()
    else -> this
}
