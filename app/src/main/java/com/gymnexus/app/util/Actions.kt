package com.gymnexus.app.util

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import com.gymnexus.app.data.BusinessProfile
import com.gymnexus.app.data.Calc
import com.gymnexus.app.data.Dates
import com.gymnexus.app.data.GymLocation
import com.gymnexus.app.data.Member
import com.gymnexus.app.data.MemberRow
import com.gymnexus.app.data.Payment
import com.gymnexus.app.data.Subscription
import java.io.File

object Actions {
    private fun digits(phone: String): String {
        val d = phone.filter { it.isDigit() }
        return if (d.length == 10) "91$d" else d
    }

    fun whatsapp(ctx: Context, phone: String, text: String) {
        val uri = Uri.parse("https://wa.me/${digits(phone)}?text=${Uri.encode(text)}")
        start(ctx, Intent(Intent.ACTION_VIEW, uri))
    }

    fun sms(ctx: Context, phone: String, text: String) {
        start(ctx, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).putExtra("sms_body", text))
    }

    fun call(ctx: Context, phone: String) {
        start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    fun share(ctx: Context, text: String) {
        start(ctx, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share"))
    }

    private fun start(ctx: Context, i: Intent) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (e: ActivityNotFoundException) { Toast.makeText(ctx, "No app found for this action", Toast.LENGTH_SHORT).show() }
    }

    /** Copies the chosen logo into private storage and returns its path. */
    fun saveLogo(ctx: Context, uri: Uri): String? = try {
        val f = File(ctx.filesDir, "business_logo.png")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input) ?: return null
            val scale = 512f / maxOf(bmp.width, bmp.height)
            val out = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            f.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        f.absolutePath + "?v=" + System.currentTimeMillis()
    } catch (e: Exception) { null }

    fun logoFile(path: String?): File? = path?.substringBefore("?")?.let { File(it) }?.takeIf { it.exists() }

    /** Saves a file into Downloads/GymNexus and returns a user-facing message. */
    fun saveToDownloads(ctx: Context, name: String, mime: String, bytes: ByteArray): String {
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                val cv = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/GymNexus")
                }
                val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv)!!
                ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
            } else {
                val dir = File(ctx.getExternalFilesDir(null), "GymNexus").apply { mkdirs() }
                File(dir, name).writeBytes(bytes)
            }
            "Saved to Downloads/GymNexus/$name"
        } catch (e: Exception) { "Could not save: ${e.message}" }
    }

    fun duesCsv(rows: List<MemberRow>, locations: Map<Long, GymLocation>): ByteArray {
        val sb = StringBuilder("Name,Phone,Location,Plan,End date,Days left,Payable,Paid,Balance,Status\n")
        rows.forEach { r ->
            fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
            sb.append(listOf(
                q(r.member.name), q(r.member.phone), q(locations[r.member.locationId]?.name ?: ""),
                q(r.subscription?.planName ?: ""), Dates.format(r.subscription?.endEpochDay),
                (r.daysLeft ?: "").toString(), (r.subscription?.payable ?: 0.0).toString(),
                r.paid.toString(), r.balance.toString(), r.status.name
            ).joinToString(",")).append('\n')
        }
        return sb.toString().toByteArray()
    }

    fun receiptPdf(
        profile: BusinessProfile, location: GymLocation?, member: Member, sub: Subscription,
        payment: Payment, totalPaid: Double
    ): ByteArray {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(420, 595, 1).create())
        val c = page.canvas
        val navy = 0xFF111827.toInt(); val plum = 0xFF5B4B8A.toInt(); val grey = 0xFF64748B.toInt()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFC9B8FF.toInt(); c.drawRect(0f, 0f, 420f, 90f, p)
        var x = 24f
        logoFile(profile.logoPath)?.let { f ->
            BitmapFactory.decodeFile(f.absolutePath)?.let { b ->
                c.drawBitmap(Bitmap.createScaledBitmap(b, 56, 56, true), 24f, 17f, null); x = 92f
            }
        }
        p.color = navy; p.textSize = 20f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(profile.name, x, 44f, p)
        p.textSize = 11f; p.typeface = Typeface.DEFAULT; p.color = plum
        c.drawText(listOfNotNull(location?.name, location?.address?.takeIf { it.isNotBlank() }).joinToString(" · "), x, 62f, p)
        c.drawText(profile.phone, x, 76f, p)

        p.color = navy; p.textSize = 16f; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("Payment Receipt", 24f, 126f, p)
        p.textSize = 11f; p.typeface = Typeface.DEFAULT; p.color = grey
        c.drawText("Receipt #${payment.receiptNo}   ·   ${Dates.format(payment.epochDay)}", 24f, 144f, p)

        val cur = profile.currency
        val lines = listOf(
            "Member" to member.name,
            "Phone" to member.phone,
            "Plan" to sub.planName,
            "Validity" to "${Dates.format(sub.startEpochDay)} → ${Dates.format(sub.endEpochDay)}",
            "Plan amount" to Calc.money(cur, sub.amount),
            "Discount" to Calc.money(cur, sub.discount),
            "Paid now (${payment.mode})" to Calc.money(cur, payment.amount),
            "Total paid" to Calc.money(cur, totalPaid),
            "Balance due" to Calc.money(cur, (sub.payable - totalPaid).coerceAtLeast(0.0))
        )
        var y = 180f
        lines.forEach { (k, v) ->
            p.color = grey; p.typeface = Typeface.DEFAULT; c.drawText(k, 24f, y, p)
            p.color = navy; p.typeface = Typeface.DEFAULT_BOLD; c.drawText(v, 200f, y, p)
            y += 24f
        }
        p.color = 0xFFA8E6CF.toInt(); c.drawRect(0f, 555f, 420f, 595f, p)
        p.color = plum; p.textSize = 10f; p.typeface = Typeface.DEFAULT
        c.drawText("Thank you for training with us!   ·   Powered by GymNexus", 24f, 579f, p)
        doc.finishPage(page)
        val out = java.io.ByteArrayOutputStream()
        doc.writeTo(out); doc.close()
        return out.toByteArray()
    }
}
