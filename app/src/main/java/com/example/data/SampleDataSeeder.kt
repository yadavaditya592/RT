package com.example.data

import androidx.room.withTransaction

/**
 * Seeds sample industrial records matching the reference screenshots:
 * - Total Inward Qty: 552 across 11 challans
 * - Total Outward Qty: 188 across 4 dispatches
 * - Pending Balance: 364
 * - Item 7901 aggregates 10 + 10 = 20 Total Inward
 */
object SampleDataSeeder {
    suspend fun seedIfEmpty(db: AppDatabase) {
        if (db.companyDao().count() > 0 || db.inwardChallanDao().count() > 0) return
        seed(db)
    }

    suspend fun resetToSampleData(db: AppDatabase) {
        db.withTransaction {
            db.outwardDispatchDao().deleteAllDispatches()
            db.inwardChallanDao().deleteAll()
            db.companyDao().deleteAll()
            seedInternal(db)
        }
    }

    private suspend fun seed(db: AppDatabase) {
        db.withTransaction {
            seedInternal(db)
        }
    }

    private suspend fun seedInternal(db: AppDatabase) {
        val now = System.currentTimeMillis()
        val day = 86_400_000L

        val companyDao = db.companyDao()
        val inwardDao = db.inwardChallanDao()
        val outwardDao = db.outwardDispatchDao()

        val apexId = companyDao.insert(
            CompanyEntity(
                name = "Apex Auto Components",
                address = "Adityapur Industrial Area, Jamshedpur - 832109",
                gstin = "20AABCA1234F1Z5",
                sourceNote = "Adityapur Industrial Area, Jamshedpur - 832109",
                createdAt = now - 15 * day
            )
        )
        val bharatId = companyDao.insert(
            CompanyEntity(
                name = "Bharat Forge Works",
                address = "Phase 2, Gamharia Industrial Area, Jamshedpur - 832108",
                gstin = "20AABCB5678G1Z2",
                sourceNote = "Phase 2, Gamharia Industrial Area, Jamshedpur - 832108",
                createdAt = now - 14 * day
            )
        )
        val krossId = companyDao.insert(
            CompanyEntity(
                name = "KROSS LIMITED",
                address = "Jamshedpur Industrial Estate",
                gstin = "20AAACK2810L1Z8",
                sourceNote = "Extracted from Challan Photo",
                createdAt = now - 12 * day
            )
        )

        // Apex Auto Components: 20 inward (10 + 10 for 7901), 4 outward -> balance 16
        val apexIn1 = inwardDao.insert(
            InwardChallanEntity(
                companyId = apexId,
                companyName = "Apex Auto Components",
                challanNo = "AAC/26-27/113",
                dateFormatted = "24 / 12 / 2026",
                partNoAndDesc = "R. A. Shaft 7901",
                quantity = 10,
                remarks = "Batch A - CNC turning",
                createdAt = now - 7 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = apexId,
                companyName = "Apex Auto Components",
                challanNo = "AAC/26-27/114",
                dateFormatted = "26 / 12 / 2026",
                partNoAndDesc = "R. A. Shaft 7901",
                quantity = 10,
                remarks = "Batch B - Heat treatment pending",
                createdAt = now - 5 * day
            )
        )

        // Bharat Forge Works: 80 inward (50 + 30), 0 outward -> balance 80
        inwardDao.insert(
            InwardChallanEntity(
                companyId = bharatId,
                companyName = "Bharat Forge Works",
                challanNo = "BFW/26-27/201",
                dateFormatted = "23 / 12 / 2026",
                partNoAndDesc = "Drive Hub 7902",
                quantity = 50,
                remarks = "Forged blanks lot #12",
                createdAt = now - 8 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = bharatId,
                companyName = "Bharat Forge Works",
                challanNo = "BFW/26-27/202",
                dateFormatted = "27 / 12 / 2026",
                partNoAndDesc = "Wheel Hub Flange 7903",
                quantity = 30,
                remarks = "Machining job work",
                createdAt = now - 4 * day
            )
        )

        // KROSS LIMITED: 452 inward across 7 challans, 184 outward across 3 dispatches -> balance 268
        val krossIn1 = inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713410",
                dateFormatted = "18 / 12 / 2026",
                partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
                quantity = 80,
                remarks = "Spline & grinding lot",
                isAiExtracted = true,
                createdAt = now - 11 * day
            )
        )
        val krossIn2 = inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713428",
                dateFormatted = "20 / 12 / 2026",
                partNoAndDesc = "SPINDLE HOUSING - 410 7905",
                quantity = 64,
                remarks = "Facing & boring",
                isAiExtracted = true,
                createdAt = now - 10 * day
            )
        )
        val krossIn3 = inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713441",
                dateFormatted = "22 / 12 / 2026",
                partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
                quantity = 72,
                remarks = "Priority dispatch batch",
                isAiExtracted = true,
                createdAt = now - 9 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713455",
                dateFormatted = "24 / 12 / 2026",
                partNoAndDesc = "DIFFERENTIAL HUB - 332 7902",
                quantity = 56,
                remarks = "Rough turning received",
                isAiExtracted = true,
                createdAt = now - 6 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713469",
                dateFormatted = "26 / 12 / 2026",
                partNoAndDesc = "AXLE FLANGE - 582 7906",
                quantity = 60,
                remarks = "Drilling & tapping",
                isAiExtracted = true,
                createdAt = now - 3 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713477",
                dateFormatted = "27 / 12 / 2026",
                partNoAndDesc = "FRONT HUB ASSEMBLY - 7907",
                quantity = 48,
                remarks = "Finish inspection",
                isAiExtracted = true,
                createdAt = now - 2 * day
            )
        )
        inwardDao.insert(
            InwardChallanEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                challanNo = "2713485",
                dateFormatted = "28 / 12 / 2026",
                partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
                quantity = 72,
                remarks = "Latest incoming batch",
                isAiExtracted = true,
                createdAt = now - 1 * day
            )
        )
        // Sum check: 10+10 + 50+30 + (80+64+72+56+60+48+72) = 20 + 80 + 452 = 552!

        // Outward Dispatches (4 total: 1 Apex = 4, 3 Kross = 184 -> 188 total)
        val apexDisp1 = outwardDao.insertDispatch(
            OutwardDispatchEntity(
                companyId = apexId,
                companyName = "Apex Auto Components",
                dispatchNumber = 1,
                dateFormatted = "28 / 12 / 2026",
                vehicleNo = "JH05AB9993",
                remarks = "Partial finished dispatch",
                createdAt = now - 2 * day
            )
        )
        outwardDao.insertLineItems(
            listOf(
                OutwardLineItemEntity(
                    dispatchId = apexDisp1,
                    inwardChallanId = apexIn1,
                    inwardChallanNo = "AAC/26-27/113",
                    partNoAndDesc = "R. A. Shaft 7901",
                    quantityDispatched = 4
                )
            )
        )

        val krossDisp1 = outwardDao.insertDispatch(
            OutwardDispatchEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                dispatchNumber = 1,
                dateFormatted = "21 / 12 / 2026",
                vehicleNo = "JH05CD4412",
                remarks = "Completed shaft batch",
                createdAt = now - 8 * day
            )
        )
        outwardDao.insertLineItems(
            listOf(
                OutwardLineItemEntity(
                    dispatchId = krossDisp1,
                    inwardChallanId = krossIn1,
                    inwardChallanNo = "2713410",
                    partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
                    quantityDispatched = 80
                )
            )
        )

        val krossDisp2 = outwardDao.insertDispatch(
            OutwardDispatchEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                dispatchNumber = 2,
                dateFormatted = "24 / 12 / 2026",
                vehicleNo = "JH05EF7821",
                remarks = "Completed housing batch",
                createdAt = now - 5 * day
            )
        )
        outwardDao.insertLineItems(
            listOf(
                OutwardLineItemEntity(
                    dispatchId = krossDisp2,
                    inwardChallanId = krossIn2,
                    inwardChallanNo = "2713428",
                    partNoAndDesc = "SPINDLE HOUSING - 410 7905",
                    quantityDispatched = 64
                )
            )
        )

        val krossDisp3 = outwardDao.insertDispatch(
            OutwardDispatchEntity(
                companyId = krossId,
                companyName = "KROSS LIMITED",
                dispatchNumber = 3,
                dateFormatted = "29 / 12 / 2026",
                vehicleNo = "JH05GH1108",
                remarks = "Partial lot delivered",
                createdAt = now - 1 * day
            )
        )
        outwardDao.insertLineItems(
            listOf(
                OutwardLineItemEntity(
                    dispatchId = krossDisp3,
                    inwardChallanId = krossIn3,
                    inwardChallanNo = "2713441",
                    partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
                    quantityDispatched = 40
                )
            )
        )
        // Outward check: 4 + 80 + 64 + 40 = 188!
    }
}
