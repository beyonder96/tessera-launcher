package com.tessera.launcher.data.helper

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import java.text.Normalizer

@Immutable
data class ContactInfo(
    val name: String,
    val phoneNumber: String
)

class ContactSearchHelper(private val context: Context) {

    companion object {
        private val DIACRITICS_REGEX = "\\p{InCombiningDiacriticalMarks}+".toRegex()
    }

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace(DIACRITICS_REGEX, "")
            .lowercase()
            .trim()
    }

    fun searchContacts(query: String, limit: Int = 30): List<ContactInfo> {
        val trimmed = query.trim()
        if (!hasContactsPermission() || trimmed.isEmpty()) return emptyList()

        val list = mutableListOf<ContactInfo>()
        val seenKeys = HashSet<String>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        val normalizedQuery = normalize(trimmed)
        val digitQuery = trimmed.filter { it.isDigit() }

        // Usa filtro SQL quando a busca é puramente ASCII/numérica para evitar full table scan;
        // para consultas acentuadas usa prefixo inicial como filtro amplo + refinamento normalizado.
        val isAsciiOnly = trimmed.all { it.code < 128 }
        val selection: String?
        val selectionArgs: Array<String>?
        if (isAsciiOnly) {
            val likePattern = "%$trimmed%"
            if (digitQuery.isNotEmpty()) {
                selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
                selectionArgs = arrayOf(likePattern, "%$digitQuery%")
            } else {
                selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
                selectionArgs = arrayOf(likePattern)
            }
        } else {
            selection = null
            selectionArgs = null
        }

        runCatching {
            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext() && list.size < limit) {
                    val name = if (nameIndex >= 0) cursor.getString(nameIndex) ?: "Contato" else "Contato"
                    val number = if (numberIndex >= 0) cursor.getString(numberIndex) ?: "" else ""
                    if (number.isBlank()) continue

                    val normName = normalize(name)
                    val normNumber = number.filter { it.isDigit() }
                    val matchesName = normName.contains(normalizedQuery)
                    val matchesNumber = digitQuery.isNotEmpty() && normNumber.contains(digitQuery)

                    if (matchesName || matchesNumber) {
                        val dedupKey = "$name|$normNumber"
                        if (seenKeys.add(dedupKey)) {
                            list.add(ContactInfo(name = name, phoneNumber = number))
                        }
                    }
                }
            }
        }
        return list
    }

    fun callContact(phoneNumber: String) {
        val cleanTel = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (cleanTel.isEmpty()) return
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$cleanTel")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
