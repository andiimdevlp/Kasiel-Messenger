package com.kasiel.messenger.core.data.contacts

import android.content.Context
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceContact(
    val id: Long,
    val name: String,
    val phone: String,
)

@Singleton
class SystemContactsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    suspend fun contacts(): Result<List<DeviceContact>> = withContext(Dispatchers.IO) {
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone._ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )
            val result = mutableListOf<DeviceContact>()
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { cursor ->
                while (cursor.moveToNext() && result.size < 300) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1)?.trim().orEmpty()
                    val phone = cursor.getString(2)?.trim().orEmpty()
                    if (name.isNotEmpty() && phone.isNotEmpty()) {
                        result += DeviceContact(id = id, name = name, phone = phone)
                    }
                }
            }
            result
                .distinctBy { it.phone.filter(Char::isDigit) }
                .take(200)
        }
    }
}
