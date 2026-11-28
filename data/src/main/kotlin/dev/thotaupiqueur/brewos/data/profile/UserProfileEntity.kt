package dev.thotaupiqueur.brewos.data.profile

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** The single row of the local profile. Unit and appearance columns hold enum entry names. */
@Entity(tableName = "user_profile")
internal class UserProfileEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "created_at_epoch_millis") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "avatar_jpeg") val avatarJpeg: ByteArray?,
    @ColumnInfo(name = "volume_unit") val volumeUnit: String,
    @ColumnInfo(name = "mass_unit") val massUnit: String,
    @ColumnInfo(name = "temperature_unit") val temperatureUnit: String,
    @ColumnInfo(name = "gravity_unit") val gravityUnit: String,
    @ColumnInfo(name = "color_unit") val colorUnit: String,
    @ColumnInfo(name = "pressure_unit") val pressureUnit: String,
    val appearance: String,
    @ColumnInfo(name = "brewery_name", defaultValue = "''") val breweryName: String,
    /** The default is for profiles written before version 4: they are not asked to set up again. */
    @ColumnInfo(name = "setup_pending", defaultValue = "0") val setupPending: Boolean,
) {
    companion object {
        const val SINGLE_ROW_ID = 1
    }
}
