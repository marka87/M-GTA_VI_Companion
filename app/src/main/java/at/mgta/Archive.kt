package at.mgta

import java.io.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.GZIPInputStream
import org.json.JSONObject

data class MapPackage(val file: File, val name: String, val minZoom: Int, val maxZoom: Int)

// Profile written by Open GTA 6 Map's scripts/build-pmtiles.ts (v3, clustered, WebP).
internal fun inspectArchive(file: File, name: String, full: Boolean = true, check: () -> Unit = {}): MapPackage =
    RandomAccessFile(file, "r").use { input ->
        val header = ByteBuffer.wrap(ByteArray(127).also(input::readFully)).order(ByteOrder.LITTLE_ENDIAN)
        require(String(header.array(), 0, 7, Charsets.US_ASCII) == "PMTiles" && header[7].toInt() == 3)
        require(header.getInt(96) == 0x04010201)
        val min = header[100].toInt()
        val max = header[101].toInt()
        require(min in 0..max && max <= 20)
        val root = header.getLong(8)
        val metadata = header.getLong(24)
        val leaves = header.getLong(40)
        val tiles = header.getLong(56)
        val end = input.length()
        require(root == 127L && metadata in 128L..16384L && metadata < leaves && leaves <= tiles && tiles < end)
        require(metadata - root == header.getLong(16) && leaves - metadata == header.getLong(32))
        require(tiles - leaves == header.getLong(48) && end - tiles == header.getLong(64))
        val result = MapPackage(file, name, min, max)
        if (!full) return@use result

        fun unpack(start: Long, length: Long): ByteArray {
            require(length in 1L..1_048_576L)
            input.seek(start)
            val bytes = ByteArray(length.toInt()).also(input::readFully)
            return GZIPInputStream(bytes.inputStream()).use { stream ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = stream.read(buffer)
                    if (count < 0) break
                    require(out.size() + count <= 2_097_152)
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            }
        }
        val meta = JSONObject(String(unpack(metadata, leaves - metadata), Charsets.UTF_8))
        require(meta.getInt("tileSize") == 512 && meta.optString("type") == "baselayer")
        var count = 0L
        var addressed = 0L
        var nextTile = 0L
        var nextLeaf = 0L
        val signature = ByteArray(12)
        fun directory(start: Long, length: Long, leaf: Boolean) {
            check()
            val data = unpack(start, length).inputStream()
            fun number(): Long {
                var value = 0L
                for (shift in 0..49 step 7) {
                    val byte = data.read()
                    require(byte >= 0)
                    value = value or ((byte and 127).toLong() shl shift)
                    if (byte < 128) return value
                }
                error("Varint")
            }
            val n = number().also { require(it in 1L..65536L) }.toInt()
            var id = 0L
            val ids = LongArray(n) {
                val delta = number()
                require(it == 0 || delta > 0)
                id += delta
                require(id < (1L shl (2 * max + 2)) / 3)
                id
            }
            val runs = LongArray(n) { number() }
            val sizes = LongArray(n) { number() }
            var previousEnd = 0L
            for (i in ids.indices) {
                if (i % 128 == 0) check()
                val offset = number().let { if (it == 0L && i > 0) previousEnd else it - 1 }
                val size = sizes[i]
                require(offset >= 0 && size > 0)
                previousEnd = offset + size
                if (runs[i] == 0L) {
                    require(!leaf && offset == nextLeaf && previousEnd <= tiles - leaves)
                    nextLeaf = previousEnd
                    directory(leaves + offset, size, true)
                } else {
                    require(ids[i] >= nextTile && runs[i] <= (1L shl (2 * max + 2)) / 3 - ids[i])
                    nextTile = ids[i] + runs[i]
                    addressed += runs[i]
                    count++
                    require(size in 20L..4_194_304L && previousEnd <= end - tiles)
                    input.seek(tiles + offset)
                    input.readFully(signature)
                    val riff = ByteBuffer.wrap(signature).order(ByteOrder.LITTLE_ENDIAN)
                    require(riff.int == 0x46464952 && riff.int + 8L == size && riff.int == 0x50424557)
                }
            }
            require(data.available() == 0)
        }
        directory(root, metadata - root, false)
        require(count > 0 && count == header.getLong(80) && addressed == header.getLong(72))
        require(nextLeaf == tiles - leaves && header.getLong(88) in 1L..count)
        result
    }
