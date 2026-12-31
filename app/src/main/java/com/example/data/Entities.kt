package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "companies")
data class CompanyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val address: String = "",
    val gstin: String = "",
    val sourceNote: String = "Manual Entry",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "inward_challans",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId")]
)
data class InwardChallanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val companyName: String,
    val challanNo: String,
    val dateFormatted: String,
    val partNoAndDesc: String,
    val quantity: Int,
    val remarks: String = "",
    val photoUri: String? = null,
    val isAiExtracted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "outward_dispatches",
    foreignKeys = [
        ForeignKey(
            entity = CompanyEntity::class,
            parentColumns = ["id"],
            childColumns = ["companyId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("companyId")]
)
data class OutwardDispatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val companyId: Long,
    val companyName: String,
    val dispatchNumber: Int,
    val dateFormatted: String,
    val vehicleNo: String = "",
    val remarks: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "outward_line_items",
    foreignKeys = [
        ForeignKey(
            entity = OutwardDispatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["dispatchId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InwardChallanEntity::class,
            parentColumns = ["id"],
            childColumns = ["inwardChallanId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dispatchId"), Index("inwardChallanId")]
)
data class OutwardLineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dispatchId: Long,
    val inwardChallanId: Long,
    val inwardChallanNo: String,
    val partNoAndDesc: String,
    val quantityDispatched: Int
)
