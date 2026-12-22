package com.chori503.netpilot.core.data.identification

import android.content.Context
import com.chori503.netpilot.domain.identification.OuiLookup
import com.chori503.netpilot.domain.model.MacAddress
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Reader
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Vendor lookup from the bundled IEEE MA-L registry (`assets/oui.tsv`, ~40k entries, ~1 MB).
 * Loaded once, lazily, off the main thread. Works offline: no MAC ever leaves the device.
 */
@Singleton
class AssetOuiLookup @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : OuiLookup {

    private val mutex = Mutex()
    private var table: Map<String, String>? = null

    override suspend fun vendorFor(mac: MacAddress): String? =
        loadTable()[mac.oui.replace(":", "")]

    private suspend fun loadTable(): Map<String, String> = table ?: mutex.withLock {
        table ?: withContext(Dispatchers.IO) {
            context.assets.open(ASSET).bufferedReader().use(OuiTableParser::parse)
        }.also { table = it }
    }

    private companion object {
        const val ASSET = "oui.tsv"
    }
}

internal object OuiTableParser {
    private const val PREFIX_LENGTH = 6

    /** Format: `AABBCC<TAB>Vendor name`, `#` comments. Malformed lines are skipped. */
    fun parse(reader: Reader): Map<String, String> {
        val result = HashMap<String, String>(EXPECTED_ENTRIES)
        reader.forEachLine { line ->
            if (line.isEmpty() || line[0] == '#') return@forEachLine
            val tab = line.indexOf('\t')
            if (tab != PREFIX_LENGTH || tab == line.lastIndex) return@forEachLine
            result[line.substring(0, tab)] = line.substring(tab + 1)
        }
        return result
    }

    private const val EXPECTED_ENTRIES = 48_000
}
