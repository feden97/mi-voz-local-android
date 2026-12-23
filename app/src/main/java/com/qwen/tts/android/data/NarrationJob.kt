package com.qwen.tts.android.data

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import java.util.UUID

/** One private workspace per job. Only a committed receipt makes a WAV resumable. */
internal class NarrationJob private constructor(val folder: File, val settings: Properties) {
    val id: String get() = folder.name
    val count get() = settings.getProperty("count").toInt()
    val completed get() = (0 until count).takeWhile { receipt(it).isFile && wav(it).isFile }.size
    fun chunk(index: Int): String = settings.getProperty("part.$index") ?: error("Falta un fragmento.")
    private fun wav(index: Int) = File(folder, "$index.wav")
    private fun receipt(index: Int) = File(folder, "$index.properties")
    data class Part(val millis: Long, val seed: Long, val review: String)
    fun commit(index: Int, audio: FloatArray, millis: Long, seed: Long, review: String) {
        require(index in 0 until count && (index == 0 || receipt(index - 1).isFile))
        check(!receipt(index).exists())
        val temp = File(folder, "part.tmp")
        StreamingWavWriter(temp).use { it.append(audio, 24000) }
        // An interrupted save may leave an uncommitted file, especially on Windows.
        Files.move(temp.toPath(), wav(index).toPath(), StandardCopyOption.REPLACE_EXISTING)
        val data = Properties().apply {
            setProperty("hash", digest(wav(index)))
            setProperty("millis", millis.toString())
            setProperty("seed", seed.toString())
            setProperty("review", review)
        }
        write(receipt(index), data)
    }

    fun restore(index: Int, sink: StreamingWavWriter): Part {
        val file = wav(index)
        val data = read(receipt(index))
        check(file.length() in 46L..(44L + 24000L * 2 * 120) && file.length() % 2 == 0L &&
            data.getProperty("hash") == digest(file)) { "El fragmento ${index + 1} guardado está dañado." }
        val part = Part(data.getProperty("millis").toLong(), data.getProperty("seed").toLong(),
            data.getProperty("review", ""))
        RandomAccessFile(file, "r").use {
            if (index > 0) sink.appendPcm16(ByteArray(7200), 7200) // 150 ms at 24 kHz
            sink.appendPcm16(it, 44, (file.length() - 44) / 2)
        }
        return part
    }

    fun discard() {
        require(folder.parentFile?.name == "narration-jobs" && UUID.fromString(id).toString() == id)
        folder.listFiles()?.forEach { file -> if (file.isFile) file.delete() }
        folder.delete()
    }

    companion object {
        fun digest(file: File): String = hash(file.readBytes())
        fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it.toInt() and 255) }

        private fun read(file: File) = Properties().apply { file.inputStream().use { load(it) } }
        private fun write(file: File, data: Properties) {
            val temp = File(file.parentFile, "meta.tmp")
            FileOutputStream(temp).use { data.store(it, null); it.fd.sync() }
            check(temp.renameTo(file)) { "No se pudo guardar el progreso." }
        }

        fun create(root: File, chunks: List<String>, settings: Properties): NarrationJob {
            require(root.name == "narration-jobs" && chunks.size > 1)
            val folder = File(root, UUID.randomUUID().toString())
            check(folder.mkdirs()) { "No se pudo preparar la narración." }
            settings.setProperty("count", chunks.size.toString())
            chunks.forEachIndexed { i, text -> settings.setProperty("part.$i", text) }
            write(File(folder, "job.properties"), settings)
            return NarrationJob(folder, settings)
        }

        fun pending(root: File): List<NarrationJob> = root.listFiles().orEmpty().mapNotNull { folder ->
            runCatching {
                require(UUID.fromString(folder.name).toString() == folder.name && folder.canonicalFile.parentFile == root.canonicalFile)
                NarrationJob(folder, read(File(folder, "job.properties"))).also {
                    require(it.count in 2..20000)
                }
            }.getOrNull()
        }.sortedByDescending { it.folder.lastModified() }
    }
}
