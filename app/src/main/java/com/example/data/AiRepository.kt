package com.example.data

/**
 * Abstraction for AI challan photo extraction.
 * Because Firebase setup was declined, this uses [PlaceholderAiRepository] which returns
 * clearly labeled sample extractions so the full photo-first workflow remains testable offline.
 * Connect Firebase AI Logic (Gemini) to replace the placeholder with live OCR/vision parsing.
 */
data class ExtractedChallanResult(
    val companyName: String,
    val gstin: String,
    val address: String,
    val challanNo: String,
    val dateFormatted: String,
    val partNoAndDesc: String,
    val quantity: Int,
    val remarks: String,
    val isPlaceholder: Boolean = true
)

interface AiRepository {
    val isLiveAiEnabled: Boolean
    suspend fun extractChallanFromPhoto(
        fileName: String,
        todayFormatted: String
    ): ExtractedChallanResult
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiEnabled: Boolean = false

    private val sampleTemplates = listOf(
        ExtractedChallanResult(
            companyName = "KROSS LIMITED",
            gstin = "20AAACK2810L1Z8",
            address = "Extracted from Challan Photo",
            challanNo = "2713501",
            dateFormatted = "",
            partNoAndDesc = "REAR AXLE SHAFT - 582 2570 7904",
            quantity = 24,
            remarks = "Sample AI preview (requires Firebase)",
            isPlaceholder = true
        ),
        ExtractedChallanResult(
            companyName = "Apex Auto Components",
            gstin = "20AABCA1234F1Z5",
            address = "Adityapur Industrial Area, Jamshedpur - 832109",
            challanNo = "AAC/26-27/118",
            dateFormatted = "",
            partNoAndDesc = "R. A. Shaft 7901",
            quantity = 12,
            remarks = "Sample AI preview (requires Firebase)",
            isPlaceholder = true
        ),
        ExtractedChallanResult(
            companyName = "Bharat Forge Works",
            gstin = "20AABCB5678G1Z2",
            address = "Phase 2, Gamharia Industrial Area, Jamshedpur - 832108",
            challanNo = "BFW/26-27/204",
            dateFormatted = "",
            partNoAndDesc = "Drive Hub 7902",
            quantity = 18,
            remarks = "Sample AI preview (requires Firebase)",
            isPlaceholder = true
        )
    )

    override suspend fun extractChallanFromPhoto(
        fileName: String,
        todayFormatted: String
    ): ExtractedChallanResult {
        val index = kotlin.math.abs(fileName.hashCode()) % sampleTemplates.size
        val template = sampleTemplates[index]
        val suffix = (System.currentTimeMillis() % 900 + 100).toString()
        val challanNo = when {
            template.challanNo.contains("/") -> "${template.challanNo.substringBeforeLast('/')}/$suffix"
            else -> "2713$suffix"
        }
        return template.copy(
            challanNo = challanNo,
            dateFormatted = todayFormatted,
            isPlaceholder = true
        )
    }
}
