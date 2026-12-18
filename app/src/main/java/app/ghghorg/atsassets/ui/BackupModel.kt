package app.ghghorg.atsassets.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Backup and restore as the screen draws it (section 6, Backup export and restore entry; wireframe 10e frames A and B;
 * CR2, 31), and the last backup as More and that screen show it (section 9, C15). Plain Kotlin: the screens pick the
 * approved string for each and put these values in.
 */

/**
 * The last backup as shown: the export moment's [date] (YYYY-MM-DD) and, since CR13 (51; AC-77), its [time] (hh:mm:ss in
 * 24 hours) in the device's zone, and that zone's abbreviation [zone] as the platform gives it for that moment, a short
 * name or an offset (C15). The only shown date that is not in New York time, so it carries no "ET" (AC-09).
 */
data class LastBackup(
    val date: String,
    val time: String,
    val zone: String,
)

/** Why Back up now is inactive, when a line says so. [NO_DATA]: the app holds no data (31 decision 6). */
enum class BackupBlocked {
    NO_DATA,
}

/**
 * [lastBackup] is null for "never backed up". [interrupted]: a backup's write never ended, and its file may be
 * unfinished (decision 7). [canBackUp]: Back up now is active. [blocked]: why it is not, when a line says why.
 * [writing]: the file is being written (the indicator). [outcome]: how the last export on this screen ended, with none
 * under way. [backEnabled]: "<" and Android Back leave the screen. 33b: [canRestore]: Restore from backup file is active;
 * [restoreOffline]: it is not because the phone is offline, and a line says so (section 8, restore step 1; AC-08).
 */
data class BackupModel(
    val lastBackup: LastBackup?,
    val interrupted: Boolean,
    val canBackUp: Boolean,
    val blocked: BackupBlocked?,
    val writing: Boolean,
    val outcome: BackupOutcome?,
    val backEnabled: Boolean,
    val canRestore: Boolean,
    val restoreOffline: Boolean,
)

/** Why a backup is due (spec section 9; 32): there is none yet ([NEVER]), or the last one is more than 7 days old ([OLD]). */
enum class BackupDue {
    NEVER,
    OLD,
}

/**
 * Overall's backup reminder as the screen draws it (view 1, wireframe 01 marker 1; CR2, 32). [due] is why the banner
 * shows, null when it does not: no backup is due, or it was dismissed. [lastBackup] is for the [BackupDue.OLD] banner
 * and the saved line. [canAct]: Back up now is active. [canDismiss]: Dismiss is active; it needs no data in the app
 * (Deploy finding 2). [writing] and [outcome] are the line of an export started from the banner (decision 1): under the
 * banner, or alone in its place once a backup is no longer due.
 */
data class BackupReminderModel(
    val due: BackupDue?,
    val lastBackup: LastBackup?,
    val canAct: Boolean,
    val canDismiss: Boolean,
    val writing: Boolean,
    val outcome: BackupOutcome?,
)

object Backups {
    // The zone's short name, or its offset where it has none; fixed English, whatever the phone's language.
    private val ZONE_NAME: DateTimeFormatter = DateTimeFormatter.ofPattern("zzz", Locale.US)

    // CR13 (51): hh:mm:ss in 24 hours, the second cut off below (not rounded); ASCII digits whatever the phone's language.
    private val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)

    /**
     * [moment] as shown in [zone]: no zone is stored with a backup, so the same moment shows another date, time or
     * abbreviation after the phone's zone changes (C15). Null for no backup.
     */
    fun lastBackup(
        moment: Instant?,
        zone: ZoneId,
    ): LastBackup? = moment?.atZone(zone)?.let {
        LastBackup(date = it.toLocalDate().toString(), time = TIME.format(it), zone = ZONE_NAME.format(it))
    }

    /**
     * The screen. Back up now is active only with data in the app, no export under way and no other save running; the
     * line saying why not is for no data only. A result shows once the export has ended. 33b: Restore from backup file is
     * active online, with no export under way and no other save running; it needs no data in the app (a fresh install
     * restores too); offline, a line says why.
     */
    fun screen(
        lastBackup: Instant?,
        zone: ZoneId,
        interrupted: Boolean,
        holdsData: Boolean,
        stage: BackupStage?,
        outcome: BackupOutcome?,
        saving: Boolean,
        online: Boolean = true,
    ): BackupModel = BackupModel(
        lastBackup = lastBackup(lastBackup, zone),
        interrupted = interrupted,
        canBackUp = holdsData && stage == null && !saving,
        blocked = if (holdsData) null else BackupBlocked.NO_DATA,
        writing = stage == BackupStage.WRITING,
        outcome = if (stage == null) outcome else null,
        backEnabled = stage == null && !saving,
        canRestore = online && stage == null && !saving,
        restoreOffline = !online,
    )

    /**
     * Overall's reminder (32), null when Overall shows nothing of it. [due] is K6's answer and [dismissed] the
     * dismissal since the app was last opened. Both buttons wait while an export is under way or another save runs; Back
     * up now also needs data in the app. A result shows once the export has ended.
     */
    fun reminder(
        lastBackup: Instant?,
        zone: ZoneId,
        due: Boolean,
        dismissed: Boolean,
        holdsData: Boolean,
        stage: BackupStage?,
        outcome: BackupOutcome?,
        saving: Boolean,
    ): BackupReminderModel? {
        val reason =
            when {
                !due || dismissed -> null
                lastBackup == null -> BackupDue.NEVER
                else -> BackupDue.OLD
            }
        val writing = stage == BackupStage.WRITING
        val ended = if (stage == null) outcome else null
        if (reason == null && !writing && ended == null) return null
        return BackupReminderModel(
            due = reason,
            lastBackup = lastBackup(lastBackup, zone),
            canAct = holdsData && stage == null && !saving,
            canDismiss = stage == null && !saving,
            writing = writing,
            outcome = ended,
        )
    }
}
