package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.longOrNull

data class BloomMemory(
    val heapAlloc: Long = 0,
    val heapInuse: Long = 0,
    val heapIdle: Long = 0,
    val heapReleased: Long = 0,
    val heapSys: Long = 0,
    val stackInuse: Long = 0,
    val stackSys: Long = 0,
    val mspanInuse: Long = 0,
    val mcacheInuse: Long = 0,
    val buckHashSys: Long = 0,
    val gcSys: Long = 0,
    val otherSys: Long = 0,
    val sys: Long = 0,
) {
    companion object {
        val ZERO = BloomMemory()

        fun fromJson(json: JSONObject): BloomMemory = BloomMemory(
            heapAlloc = json.longOrNull("heapAlloc") ?: 0,
            heapInuse = json.longOrNull("heapInuse") ?: 0,
            heapIdle = json.longOrNull("heapIdle") ?: 0,
            heapReleased = json.longOrNull("heapReleased") ?: 0,
            heapSys = json.longOrNull("heapSys") ?: 0,
            stackInuse = json.longOrNull("stackInuse") ?: 0,
            stackSys = json.longOrNull("stackSys") ?: 0,
            mspanInuse = json.longOrNull("mspanInuse") ?: 0,
            mcacheInuse = json.longOrNull("mcacheInuse") ?: 0,
            buckHashSys = json.longOrNull("buckHashSys") ?: 0,
            gcSys = json.longOrNull("gcSys") ?: 0,
            otherSys = json.longOrNull("otherSys") ?: 0,
            sys = json.longOrNull("sys") ?: 0,
        )
    }
}
