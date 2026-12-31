package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanyDao {
    @Query("SELECT * FROM companies ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CompanyEntity>>

    @Query("SELECT * FROM companies WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name)) LIMIT 1")
    suspend fun findByName(name: String): CompanyEntity?

    @Query("SELECT * FROM companies WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): CompanyEntity?

    @Query("SELECT COUNT(*) FROM companies")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(company: CompanyEntity): Long

    @Update
    suspend fun update(company: CompanyEntity)

    @Query("DELETE FROM companies WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM companies")
    suspend fun deleteAll()
}

@Dao
interface InwardChallanDao {
    @Query("SELECT * FROM inward_challans ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<InwardChallanEntity>>

    @Query("SELECT * FROM inward_challans WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): InwardChallanEntity?

    @Query("SELECT COUNT(*) FROM inward_challans")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(challan: InwardChallanEntity): Long

    @Update
    suspend fun update(challan: InwardChallanEntity)

    @Query("DELETE FROM inward_challans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM inward_challans")
    suspend fun deleteAll()
}

@Dao
interface OutwardDispatchDao {
    @Query("SELECT * FROM outward_dispatches ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<OutwardDispatchEntity>>

    @Query("SELECT * FROM outward_line_items")
    fun observeAllLineItems(): Flow<List<OutwardLineItemEntity>>

    @Query("SELECT COALESCE(MAX(dispatchNumber), 0) FROM outward_dispatches WHERE companyId = :companyId")
    suspend fun getMaxDispatchNumber(companyId: Long): Int

    @Query("SELECT COALESCE(SUM(quantityDispatched), 0) FROM outward_line_items WHERE inwardChallanId = :inwardChallanId")
    suspend fun getDispatchedQtyForInward(inwardChallanId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDispatch(dispatch: OutwardDispatchEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLineItems(items: List<OutwardLineItemEntity>)

    @Query("DELETE FROM outward_dispatches WHERE id = :id")
    suspend fun deleteDispatchById(id: Long)

    @Query("DELETE FROM outward_dispatches")
    suspend fun deleteAllDispatches()
}
