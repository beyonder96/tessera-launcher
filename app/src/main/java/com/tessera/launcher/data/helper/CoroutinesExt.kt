package com.tessera.launcher.data.helper

import kotlinx.coroutines.CancellationException

/**
 * Executa [block] capturando exceções recuperáveis em Result, mas preservando
 * estritamente [CancellationException] para respeitar o cancelamento estruturado de coroutines.
 */
suspend inline fun <R> runSuspendCatching(crossinline block: suspend () -> R): Result<R> {
    return try {
        Result.success(block())
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        Result.failure(t)
    }
}
