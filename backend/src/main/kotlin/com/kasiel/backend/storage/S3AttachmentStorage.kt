package com.kasiel.backend.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.core.sync.RequestBody
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.S3Configuration
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.PutObjectRequest
import software.amazon.awssdk.services.s3.presigner.S3Presigner
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest
import java.net.URI
import java.time.Duration

data class S3Settings(
    val bucket: String,
    val region: String,
    val accessKey: String,
    val secretKey: String,
    val endpoint: String? = null,
    val pathStyle: Boolean = true,
)

/**
 * Implementação S3/S3-compatível (MinIO, R2, Wasabi).
 * Não é ativada por padrão; o app usa LocalAttachmentStorage até STORAGE_MODE=s3.
 */
class S3AttachmentStorage(
    private val settings: S3Settings,
) : AttachmentStorage {

    override val mode: String = "s3"

    private val credentials = StaticCredentialsProvider.create(
        AwsBasicCredentials.create(settings.accessKey, settings.secretKey),
    )

    private val client: S3Client = S3Client.builder()
        .region(Region.of(settings.region))
        .credentialsProvider(credentials)
        .also { builder ->
            settings.endpoint?.let { builder.endpointOverride(URI.create(it)) }
            builder.serviceConfiguration(
                S3Configuration.builder()
                    .pathStyleAccessEnabled(settings.pathStyle)
                    .build(),
            )
        }
        .build()

    private val presigner: S3Presigner = S3Presigner.builder()
        .region(Region.of(settings.region))
        .credentialsProvider(credentials)
        .also { builder ->
            settings.endpoint?.let { builder.endpointOverride(URI.create(it)) }
        }
        .build()

    override suspend fun targets(key: String, contentType: String, origin: String): UploadTargets =
        withContext(Dispatchers.IO) {
            val upload = presigner.presignPutObject(
                PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(15))
                    .putObjectRequest {
                        it.bucket(settings.bucket).key(key).contentType(contentType)
                    }
                    .build(),
            )
            val download = presigner.presignGetObject(
                GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(15))
                    .getObjectRequest {
                        it.bucket(settings.bucket).key(key)
                    }
                    .build(),
            )
            UploadTargets(
                uploadUrl = upload.url().toString(),
                downloadUrl = download.url().toString(),
            )
        }

    override suspend fun put(key: String, bytes: ByteArray, contentType: String) =
        withContext(Dispatchers.IO) {
            client.putObject(
                PutObjectRequest.builder()
                    .bucket(settings.bucket)
                    .key(key)
                    .contentType(contentType)
                    .build(),
                RequestBody.fromBytes(bytes),
            )
            Unit
        }

    override suspend fun get(key: String): StoredObject? = withContext(Dispatchers.IO) {
        runCatching {
            client.getObject(
                GetObjectRequest.builder().bucket(settings.bucket).key(key).build(),
            ).use { stream ->
                StoredObject(
                    bytes = stream.readAllBytes(),
                    contentType = stream.response().contentType() ?: "application/octet-stream",
                )
            }
        }.getOrNull()
    }

    override suspend fun delete(key: String) = withContext(Dispatchers.IO) {
        client.deleteObject {
            it.bucket(settings.bucket).key(key)
        }
        Unit
    }
}
