package com.montazh.app

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

data class ContactInfo(
    val first: String = "",
    val last: String = "",
    val phones: List<String> = emptyList(),
    val city: String = "",
    val street: String = "",
)

/** Читает выбранный контакт. Требует разрешения READ_CONTACTS. */
fun readContact(ctx: Context, uri: Uri): ContactInfo? {
    val cr = ctx.contentResolver
    var id: String? = null
    var display = ""
    try {
        cr.query(uri, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.DISPLAY_NAME), null, null, null)
            ?.use { cur ->
                if (cur.moveToFirst()) {
                    id = cur.getString(0)
                    display = cur.getString(1) ?: ""
                }
            }
    } catch (e: Exception) {
        return null
    }
    val contactId = id ?: return null

    var first = ""
    var last = ""
    try {
        cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
                ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME,
            ),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE),
            null,
        )?.use { cur ->
            if (cur.moveToFirst()) {
                first = cur.getString(0) ?: ""
                last = cur.getString(1) ?: ""
            }
        }
    } catch (e: Exception) {
        // Имя возьмём из общего поля ниже.
    }
    if (first.isBlank() && last.isBlank() && display.isNotBlank()) {
        val parts = display.trim().split(Regex("\\s+"))
        first = parts.firstOrNull() ?: ""
        last = parts.drop(1).joinToString(" ")
    }

    val phones = mutableListOf<String>()
    try {
        cr.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null,
        )?.use { cur ->
            while (cur.moveToNext()) {
                val n = (cur.getString(0) ?: "").trim()
                if (n.isNotBlank() && phones.none { com.montazh.app.data.Logic.normPhone(it) == com.montazh.app.data.Logic.normPhone(n) }) {
                    phones.add(n)
                }
            }
        }
    } catch (e: Exception) {
        // Телефона может не быть.
    }

    var city = ""
    var street = ""
    try {
        cr.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.StructuredPostal.CITY,
                ContactsContract.CommonDataKinds.StructuredPostal.STREET,
            ),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId, ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE),
            null,
        )?.use { cur ->
            if (cur.moveToFirst()) {
                city = cur.getString(0) ?: ""
                street = cur.getString(1) ?: ""
            }
        }
    } catch (e: Exception) {
        // Адреса может не быть.
    }

    return ContactInfo(first.trim(), last.trim(), phones, city.trim(), street.trim())
}
