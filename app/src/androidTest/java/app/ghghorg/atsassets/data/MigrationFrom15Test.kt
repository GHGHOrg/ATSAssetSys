package app.ghghorg.atsassets.data

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * CR10 (48 step 2; AC-74, AC-35, plan/release.md section 3): the database of 1.3.0, schema version 15, opens as version
 * 16 with every row kept and no high or low until the first refresh. Room's MigrationTestHelper builds the version 15
 * database from 15.json, runs AutoMigration(15, 16) and validates it against 16.json; then the app's Room builder reads
 * the rows, and a refresh's save writes the day's high and low beside the price (the DAO's SQL, which no unit test runs).
 */
@RunWith(AndroidJUnit4::class)
class MigrationFrom15Test {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val passphrase = ByteArray(32) { 7 }
    private val file: File =
        File(instrumentation.targetContext.cacheDir, "migration-from-15.db").also { db ->
            System.loadLibrary("sqlcipher")
            listOf("", "-journal", "-wal", "-shm").forEach { File(db.path + it).delete() }
        }

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation,
            file,
            SQLCipherDriver(passphrase, null, null),
            AtsDatabase::class,
        )

    @Test
    fun aVersion15Database_opensAsVersion16_withEveryRowKept_andNoHighOrLowUntilARefresh() {
        runBlocking {
            helper.createDatabase(15).let { connection ->
                try {
                    connection.execSQL(
                        "INSERT INTO instruments (ticker, assetType, verified, price, priceTime, priceStale, pricePreviousClose, " +
                            "sourceSector, sourceGeography, profileAsked) " +
                            "VALUES ('AAPL', 'STOCK', 1, '348.9100', 1793304000, 1, '343.83', 'Technology', 'US', 1)",
                    )
                } finally {
                    connection.close()
                }
            }
            // Runs AutoMigration(15, 16) and checks every table against 16.json; it throws on any difference.
            helper.runMigrationsAndValidate(16).close()
        }
        val kept =
            InstrumentRow(
                ticker = "AAPL",
                assetType = "STOCK",
                verified = true,
                price = "348.9100",
                priceTime = 1_793_304_000L,
                priceStale = true,
                pricePreviousClose = "343.83",
                priceHigh = null,
                priceLow = null,
                sourceSector = "Technology",
                sourceGeography = "US",
                profileAsked = true,
            )
        val database =
            Room
                .databaseBuilder<AtsDatabase>(instrumentation.targetContext, file.absolutePath)
                .setDriver(SQLCipherDriver(passphrase, null, null))
                .build()
        try {
            runBlocking {
                val dao = database.instrumentDao()
                assertEquals(listOf(kept), dao.loadAll())
                assertEquals(null, dao.loadAll().single().toInstrument().price!!.high)
                // A refresh's save writes the high and low with the price and clears the stale flag (section 7).
                dao.savePrices(
                    mapOf("AAPL" to StoredPrice("348.91", 1_793_390_400L, "343.83", "351.43", "347.3")),
                    emptyList(),
                    emptyMap(),
                    emptyList(),
                )
                val refreshed = dao.loadAll().single()
                assertEquals("351.43", refreshed.priceHigh)
                assertEquals("347.3", refreshed.priceLow)
                assertEquals(false, refreshed.priceStale)
                // A quote without them clears them: they are replaced with the price, never kept from an older quote.
                dao.savePrices(mapOf("AAPL" to StoredPrice("349", 1_793_476_800L, null)), emptyList(), emptyMap(), emptyList())
                assertEquals(null, dao.loadAll().single().priceHigh)
                assertEquals(null, dao.loadAll().single().priceLow)
            }
        } finally {
            database.close()
        }
    }
}
