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
 * CR14 (52 step 2; AC-35, AC-83, plan/release.md section 3): the database of 2.0.0, schema version 17, opens as version
 * 18 with every row kept and no holdings sort order. Room's MigrationTestHelper builds the version 17 database from
 * 17.json, runs AutoMigration(17, 18) and validates it against 18.json; then the app's Room builder reads the rows, and
 * the order is saved and cleared through the DAO's SQL, which no unit test runs, keeping every other column.
 */
@RunWith(AndroidJUnit4::class)
class MigrationFrom17Test {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val passphrase = ByteArray(32) { 7 }
    private val file: File =
        File(instrumentation.targetContext.cacheDir, "migration-from-17.db").also { db ->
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
    fun aVersion17Database_opensAsVersion18_withEveryRowKept_andNoHoldingsOrder() {
        runBlocking {
            helper.createDatabase(17).let { connection ->
                try {
                    connection.execSQL(
                        "INSERT INTO settings (id, autoLock, tabOrder, priceKey, lastBackupAt, backupUnfinished, historyKey) " +
                            "VALUES (1, 'IDLE_5_MIN', 'cash;more;portfolios;overall', 'abc123', 1700000000000, NULL, 'm4ss1veK3y7Q2X')",
                    )
                    connection.execSQL("INSERT INTO closes (ticker, date, value) VALUES ('ORLY', '2025-06-09', '91.71')")
                } finally {
                    connection.close()
                }
            }
            // Runs AutoMigration(17, 18) and checks every table against 18.json; it throws on any difference.
            helper.runMigrationsAndValidate(18).close()
        }
        val database =
            Room
                .databaseBuilder<AtsDatabase>(instrumentation.targetContext, file.absolutePath)
                .setDriver(SQLCipherDriver(passphrase, null, null))
                .build()
        try {
            runBlocking {
                val settings = database.settingsDao()
                val migrated =
                    SettingsRow(
                        autoLock = "IDLE_5_MIN",
                        tabOrder = "cash;more;portfolios;overall",
                        priceKey = "abc123",
                        lastBackupAt = 1_700_000_000_000L,
                        backupUnfinished = null,
                        historyKey = "m4ss1veK3y7Q2X",
                        holdingsOrder = null,
                    )
                assertEquals(migrated, settings.load())
                assertEquals(listOf(CloseRow("ORLY", "2025-06-09", "91.71")), database.closeDao().loadAll())

                // The order is a column of its own: saving it keeps every other column, and so does a later key save.
                settings.saveHoldingsOrder("gain_percent:reversed")
                assertEquals(migrated.copy(holdingsOrder = "gain_percent:reversed"), settings.load())
                settings.saveHistoryKey(null)
                assertEquals(migrated.copy(holdingsOrder = "gain_percent:reversed", historyKey = null), settings.load())
            }
        } finally {
            database.close()
        }
    }
}
