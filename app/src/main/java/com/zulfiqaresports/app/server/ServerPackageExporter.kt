package com.zulfiqaresports.app.server

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/** Exports the verified companion-server source package bundled with this app build. */
object ServerPackageExporter {
    const val FILE_NAME = "ZULFIQAR-E-SPORTS-SERVER-SOURCE-v1.3.0.zip"
    const val PACKAGE_VERSION = "1.3.0"
    const val ASSET_PATH = "server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
    const val EXPECTED_SIZE_BYTES = 116_151L
    const val EXPECTED_SHA256 = "e1cb513458950b3334b20bad7aa14ce0c0a0de7c49326651af9860f7de8000dd"

    data class ExportResult(
        val fileName: String,
        val bytesWritten: Long,
        val sha256: String,
        val packageVersion: String
    )

    /**
     * Verifies the packaged source archive in app-private cache before writing it to the
     * user-selected document. The archive is copied in bounded chunks; it is never loaded
     * into a single large byte array.
     */
    fun export(context: Context, destination: Uri): ExportResult {
        val verifiedCopy = File.createTempFile("zfq_server_package_", ".zip", context.cacheDir)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var totalBytes = 0L
            context.assets.open(ASSET_PATH).use { input ->
                FileOutputStream(verifiedCopy).use { output ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        totalBytes += count
                        require(totalBytes <= EXPECTED_SIZE_BYTES) {
                            "Bundled server package is larger than the verified release size"
                        }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }

            val actualSha256 = digest.digest().toHexString()
            check(totalBytes == EXPECTED_SIZE_BYTES) {
                "Bundled server package size mismatch. Expected $EXPECTED_SIZE_BYTES bytes, found $totalBytes"
            }
            check(actualSha256 == EXPECTED_SHA256) {
                "Bundled server package checksum mismatch. Export cancelled to protect source integrity"
            }

            val output = context.contentResolver.openOutputStream(destination, "w")
                ?: error("Selected destination could not be opened for writing")
            output.use { destinationStream ->
                verifiedCopy.inputStream().use { source ->
                    val buffer = ByteArray(COPY_BUFFER_BYTES)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        destinationStream.write(buffer, 0, count)
                    }
                    destinationStream.flush()
                }
            }

            return ExportResult(
                fileName = FILE_NAME,
                bytesWritten = totalBytes,
                sha256 = actualSha256,
                packageVersion = PACKAGE_VERSION
            )
        } finally {
            verifiedCopy.delete()
        }
    }

    private fun ByteArray.toHexString(): String = joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xff)
    }

    private const val COPY_BUFFER_BYTES = 32 * 1024
}
