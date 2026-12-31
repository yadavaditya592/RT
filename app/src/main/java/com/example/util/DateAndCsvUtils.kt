package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CompanyEntity
import com.example.ui.InwardChallanUi
import com.example.ui.OutwardDispatchUi
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private fun formatter(): SimpleDateFormat =
        SimpleDateFormat("dd / MM / yyyy", Locale.getDefault())

    fun todayFormatted(): String = formatter().format(Date())

    fun formatMillis(millis: Long): String {
        val sdf = SimpleDateFormat("dd / MM / yyyy", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }

    fun compactDate(dateFormatted: String): String =
        dateFormatted.replace(" / ", "-").replace("/", "-")
}

object PhotoStorageUtils {
    fun copyUriToInternalStorage(context: Context, sourceUri: Uri): String? {
        return try {
            val dir = File(context.filesDir, "challan_photos").apply { mkdirs() }
            val destFile = File(dir, "challan_${System.currentTimeMillis()}_${sourceUri.hashCode()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val photoFile = File(dir, "snap_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return uri to photoFile
    }
}

object CsvExportUtils {
    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    fun shareLedgerCsv(
        context: Context,
        companies: List<CompanyEntity>,
        inwards: List<InwardChallanUi>,
        outwards: List<OutwardDispatchUi>
    ): Result<Unit> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("R. T. ENGINEERING - JOB WORK & CHALLAN LEDGER EXPORT")
        sb.appendLine("Exported On,${escapeCsv(DateUtils.todayFormatted())}")
        sb.appendLine()

        sb.appendLine("SECTION 1: COMPANY LEDGER SUMMARY")
        sb.appendLine("Company Name,GSTIN,Address,Total Inward,Total Outward,Pending Balance")
        companies.forEach { company ->
            val inwardSum = inwards.filter { it.entity.companyId == company.id }.sumOf { it.entity.quantity }
            val outwardSum = outwards.filter { it.entity.companyId == company.id }.sumOf { it.totalQty }
            sb.appendLine(
                listOf(
                    escapeCsv(company.name),
                    escapeCsv(company.gstin),
                    escapeCsv(company.address),
                    inwardSum.toString(),
                    outwardSum.toString(),
                    (inwardSum - outwardSum).toString()
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("SECTION 2: INWARD CHALLANS")
        sb.appendLine("Date,Company,Challan No,Maal / Part No & Description,Inward Qty,Dispatched Qty,Balance,AI Extracted,Remarks")
        inwards.forEach { item ->
            sb.appendLine(
                listOf(
                    escapeCsv(item.entity.dateFormatted),
                    escapeCsv(item.entity.companyName),
                    escapeCsv(item.entity.challanNo),
                    escapeCsv(item.entity.partNoAndDesc),
                    item.entity.quantity.toString(),
                    item.dispatchedQty.toString(),
                    item.availableQty.toString(),
                    if (item.entity.isAiExtracted) "Yes" else "No",
                    escapeCsv(item.entity.remarks)
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("SECTION 3: OUTWARD DISPATCHES")
        sb.appendLine("Date,Company,Outward Challan #,Vehicle No,Inward Challan Ref,Part No & Description,Dispatched Qty,Remarks")
        outwards.forEach { dispatch ->
            dispatch.lineItems.forEach { line ->
                sb.appendLine(
                    listOf(
                        escapeCsv(dispatch.entity.dateFormatted),
                        escapeCsv(dispatch.entity.companyName),
                        "#${dispatch.entity.dispatchNumber}",
                        escapeCsv(dispatch.entity.vehicleNo),
                        escapeCsv(line.inwardChallanNo),
                        escapeCsv(line.partNoAndDesc),
                        line.quantityDispatched.toString(),
                        escapeCsv(dispatch.entity.remarks)
                    ).joinToString(",")
                )
            }
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val fileName = "RT_Engineering_Ledger_${System.currentTimeMillis()}.csv"
        val file = File(exportDir, fileName)
        file.writeText(sb.toString())

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "R. T. Engineering - Job Work Ledger CSV")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export Ledger CSV"))
    }
}
