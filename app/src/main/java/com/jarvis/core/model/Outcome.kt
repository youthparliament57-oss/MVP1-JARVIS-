package com.jarvis.core.model

/**
 * Explicit domain-safe two-sided result abstraction.
 * Avoids mixing up Kotlin's single-type-parameter [kotlin.Result].
 */
sealed class Outcome<out S, out F> {
    data class Success<out S>(val data: S) : Outcome<S, Nothing>()
    data class Failure<out F>(val error: F) : Outcome<Nothing, F>()

    val isSuccess: Boolean get() = this is Success
    val isFailure: Boolean get() = this is Failure

    fun getOrNull(): S? = when (this) {
        is Success -> data
        is Failure -> null
    }

    fun errorOrNull(): F? = when (this) {
        is Success -> null
        is Failure -> error
    }

    inline fun <R> map(transform: (S) -> R): Outcome<R, F> {
        return when (this) {
            is Success -> Success(transform(data))
            is Failure -> this
        }
    }

    inline fun <R> flatMap(transform: (S) -> Outcome<R, @UnsafeVariance F>): Outcome<R, F> {
        return when (this) {
            is Success -> transform(data)
            is Failure -> this
        }
    }
}
