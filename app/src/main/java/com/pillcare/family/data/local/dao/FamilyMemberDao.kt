package com.pillcare.family.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.pillcare.family.data.local.entity.FamilyMemberEntity
import com.pillcare.family.data.local.model.FamilyMemberWithMedicines
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY createdAt ASC")
    fun observeAllMembers(): Flow<List<FamilyMemberEntity>>

    @Transaction
    @Query("SELECT * FROM family_members ORDER BY createdAt ASC")
    fun observeMembersWithMedicines(): Flow<List<FamilyMemberWithMedicines>>

    @Query("SELECT * FROM family_members WHERE id = :id")
    suspend fun getById(id: Long): FamilyMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(member: FamilyMemberEntity): Long

    @Update
    suspend fun update(member: FamilyMemberEntity)

    @Delete
    suspend fun delete(member: FamilyMemberEntity)
}
