package com.kasiel.backend.storage

import java.io.File

object StorageFactory {

    /**
     * STORAGE_MODE=local (default) usa disco; STORAGE_MODE=s3 exige as variáveis S3_*.
     */
    fun fromEnv(env: Map<String, String> = System.getenv()): AttachmentStorage {
        val mode = env["STORAGE_MODE"]?.trim()?.lowercase().orEmpty().ifEmpty { "local" }
        return when (mode) {
            "local" -> LocalAttachmentStorage(
                File(env["STORAGE_DIR"]?.takeIf { it.isNotBlank() } ?: "data/uploads"),
            )

            "s3" -> {
                val bucket = env.required("S3_BUCKET")
                val region = env.required("S3_REGION")
                val accessKey = env.required("S3_ACCESS_KEY")
                val secretKey = env.required("S3_SECRET_KEY")
                S3AttachmentStorage(
                    S3Settings(
                        bucket = bucket,
                        region = region,
                        accessKey = accessKey,
                        secretKey = secretKey,
                        endpoint = env["S3_ENDPOINT"]?.takeIf { it.isNotBlank() },
                        pathStyle = env["S3_PATH_STYLE"]?.toBooleanStrictOrNull() ?: true,
                    ),
                )
            }

            else -> error("STORAGE_MODE inválido: $mode (use local ou s3).")
        }
    }

    private fun Map<String, String>.required(name: String): String =
        this[name]?.takeIf { it.isNotBlank() }
            ?: error("Variável $name é obrigatória quando STORAGE_MODE=s3.")
}
