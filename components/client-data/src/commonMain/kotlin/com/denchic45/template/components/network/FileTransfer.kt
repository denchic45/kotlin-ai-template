/*
 * @component: ktor-file-transfer
 * @module: components:client-data
 * @targets: common, android, jvm, ios
 * @requires: arrow-core, ktor-client-core, okio, kotlinx-coroutines-core
 * @dependsOn: network-bound-resource, local-file-storage
 * @docs: components/INDEX.md
 */
package com.denchic45.template.components.network

import arrow.core.left
import arrow.core.right
import com.denchic45.template.components.files.LocalFileStorage
import com.denchic45.template.components.files.StorageRoot
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.onDownload
import io.ktor.client.plugins.onUpload
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlin.coroutines.cancellation.CancellationException

const val DEFAULT_FILE_TRANSFER_TIMEOUT_MS: Long = 120_000L

typealias TransferProgressListener = (bytesTransferred: Long, totalBytes: Long?) -> Unit

suspend fun HttpClient.uploadMultipartFile(
    url: String,
    fileName: String,
    contentType: String,
    bytes: ByteArray,
    fieldName: String = "file",
    extraFields: Map<String, String> = emptyMap(),
    timeoutMs: Long = DEFAULT_FILE_TRANSFER_TIMEOUT_MS,
    onProgress: TransferProgressListener? = null,
    block: HttpRequestBuilder.() -> Unit = {},
): RequestResult<HttpResponse> = try {
    val response = submitFormWithBinaryData(
        url = url,
        formData = formData {
            extraFields.forEach { (key, value) -> append(key, value) }
            append(
                key = fieldName,
                value = bytes,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, contentType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                },
            )
        },
    ) {
        timeout {
            requestTimeoutMillis = timeoutMs
            socketTimeoutMillis = timeoutMs
        }
        if (onProgress != null) {
            onUpload { bytesSentTotal, contentLength ->
                onProgress(bytesSentTotal, contentLength)
            }
        }
        block()
    }
    response.toFileTransferResult()
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    e.asDataFailure().left()
}

suspend fun HttpClient.uploadMultipartFile(
    url: String,
    fileName: String,
    contentType: String,
    inputProvider: InputProvider,
    fieldName: String = "file",
    extraFields: Map<String, String> = emptyMap(),
    timeoutMs: Long = DEFAULT_FILE_TRANSFER_TIMEOUT_MS,
    onProgress: TransferProgressListener? = null,
    block: HttpRequestBuilder.() -> Unit = {},
): RequestResult<HttpResponse> = try {
    val response = submitFormWithBinaryData(
        url = url,
        formData = formData {
            extraFields.forEach { (key, value) -> append(key, value) }
            append(
                key = fieldName,
                value = inputProvider,
                headers = Headers.build {
                    append(HttpHeaders.ContentType, contentType)
                    append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                },
            )
        },
    ) {
        timeout {
            requestTimeoutMillis = timeoutMs
            socketTimeoutMillis = timeoutMs
        }
        if (onProgress != null) {
            onUpload { bytesSentTotal, contentLength ->
                onProgress(bytesSentTotal, contentLength)
            }
        }
        block()
    }
    response.toFileTransferResult()
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    e.asDataFailure().left()
}

suspend fun HttpClient.downloadFileBytes(
    url: String,
    timeoutMs: Long = DEFAULT_FILE_TRANSFER_TIMEOUT_MS,
    onProgress: TransferProgressListener? = null,
    block: HttpRequestBuilder.() -> Unit = {},
): RequestResult<ByteArray> = try {
    val response = get(url) {
        timeout {
            requestTimeoutMillis = timeoutMs
            socketTimeoutMillis = timeoutMs
        }
        if (onProgress != null) {
            onDownload { bytesSentTotal, contentLength ->
                onProgress(bytesSentTotal, contentLength)
            }
        }
        block()
    }
    if (response.status.isSuccess()) {
        response.body<ByteArray>().right()
    } else {
        DataFailure.HttpFailure(
            code = response.status.value,
            message = response.status.description,
            rawBody = runCatching { response.bodyAsText() }.getOrNull(),
        ).left()
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    e.asDataFailure().left()
}

suspend fun HttpClient.downloadToStorage(
    url: String,
    storage: LocalFileStorage,
    relativePath: String,
    root: StorageRoot = StorageRoot.FILES,
    timeoutMs: Long = DEFAULT_FILE_TRANSFER_TIMEOUT_MS,
    onProgress: TransferProgressListener? = null,
    block: HttpRequestBuilder.() -> Unit = {},
): RequestResult<String> = downloadFileBytes(
    url = url,
    timeoutMs = timeoutMs,
    onProgress = onProgress,
    block = block,
).map { bytes ->
    storage.saveBytes(relativePath = relativePath, bytes = bytes, root = root)
}

private suspend fun HttpResponse.toFileTransferResult(): RequestResult<HttpResponse> {
    return if (status.isSuccess()) {
        right()
    } else {
        DataFailure.HttpFailure(
            code = status.value,
            message = status.description,
            rawBody = runCatching { bodyAsText() }.getOrNull(),
        ).left()
    }
}
