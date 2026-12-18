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
 * CR13 (51 step 7; AC-80, AC-35, plan/release.md section 3): the database of 1.4.1, schema version 16, opens as version
 * 17 with every row kept, no closes and no history key. Room's MigrationTestHelper builds the version 16 database from
 * 16.json, runs AutoMigration(16, 17) and validates it against 17.json; then the app's Room builder reads the rows, and
 * the two new parts are written through the DAOs' SQL, which no unit test runs: a kept close is never changed by a
 * second save of its ticker and date (section 7), and the history key is a column of its own beside the price key.
 */
@RunWith(AndroidJUnit4::class)
class MigrationFrom16Test {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val passphrase = ByteArray(32) { 7 }
    private val file: File =
        File(instrumentation.targetContext.cacheDir, "migration-from-16.db").also { db ->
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
    fun aVersion16Database_opensAsVersion17_withEveryRowKept_noClosesAndNoHistoryKey() {
        runBlocking {
            helper.createDatabase(16).let { connection ->
                try {
                    connection.execSQL(
                        "INSERT INTO instruments (ticker, assetType, verified, price, priceTime, priceStale, pricePreviousClose, " +
                            "priceHigh, priceLow, sourceSector, sourceGeography, profileAsked) " +
                            "VALUES ('AAPL', 'STOCK', 1, '348.9100', 1793304000, 0, '343.83', '351.43', '347.3', 'Technology', 'US', 1)",
                    )
                    connection.execSQL(
                        "INSERT INTO settings (id, autoLock, tabOrder, priceKey, lastBackupAt, backupUnfinished) " +
                            "VALUES (1, 'IDLE_5_MIN', 'cash;more;portfolios;overall', 'abc123', 1700000000000, NULL)",
                    )
                } finally {
                    connection.close()
                }
            }
            // Runs AutoMigration(16, 17) and checks every table against 17.json; it throws on any difference.
            helper.runMigrationsAndValidate(17).close()
        }
        val database =
            Room
                .databaseBuilder<AtsDatabase>(instrumentation.targetContext, file.absolutePath)
                .setDriver(SQLCipherDriver(passphrase, null, null))
                .build()
        try {
            runBlocking {
                assertEquals("351.43", database.instrumentDao().loadAll().single().priceHigh)
                val settings = database.settingsDao()
                assertEquals(
                    SettingsRow(
                        autoLock = "IDLE_5_MIN",
                        tabOrder = "cash;more;portfolios;overall",
                        priceKey = "abc123",
                        lastBackupAt = 1_700_000_000_000L,
                        backupUnfinished = null,
                        historyKey = null,
                    ),
                    settings.load(),
                )
                val closes = database.closeDao()
                assertEquals(emptyList<CloseRow>(), closes.loadAll())

                // The history key is saved beside the price key, and clearing it keeps the price key.
                settings.saveHistoryKey("m4ss1veK3y7Q2X")
                assertEquals("m4ss1veK3y7Q2X", settings.load()!!.historyKey)
                assertEquals("abc123", settings.load()!!.priceKey)
                settings.saveHistoryKey(null)
                assertEquals(null, settings.load()!!.historyKey)
                assertEquals("abc123", settings.load()!!.priceKey)

                // A kept close is never changed: a second save of the same ticker and date keeps the first value.
                closes.insertNew(listOf(CloseRow("ORLY", "2025-06-09", "91.71"), CloseRow("AAPL", "2025-06-09", "201.45")))
                closes.insertNew(listOf(CloseRow("ORLY", "2025-06-09", "1377.72"), CloseRow("ORLY", "2025-06-06", "1371.22")))
                assertEquals(
                    listOf(
                        CloseRow("AAPL", "2025-06-09", "201.45"),
                        CloseRow("ORLY", "2025-06-06", "1371.22"),
                        CloseRow("ORLY", "2025-06-09", "91.71"),
                    ),
                    closes.loadAll(),
                )
            }
        } finally {
            database.close()
        }
    }
}
