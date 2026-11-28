package dev.thotaupiqueur.brewos.data.profile

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
internal interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = :id")
    suspend fun find(id: Int = UserProfileEntity.SINGLE_ROW_ID): UserProfileEntity?

    /** Does nothing if the profile already exists, so concurrent first loads cannot overwrite it. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(profile: UserProfileEntity)

    @Upsert
    suspend fun upsert(profile: UserProfileEntity)
}
