package com.arduia.expense.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.Result
import com.arduia.expense.ui.design.FriendPhotoLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decodes a friend's stored photo (at most 512 px); no cache, so a changed photo never shows stale. */
class FriendPhotoSource(
    private val friends: FriendRepository,
) : FriendPhotoLoader {
    override suspend fun load(friendId: String): ImageBitmap? {
        return withContext(Dispatchers.IO) {
            val bytes = (friends.photo(friendId) as? Result.Success)?.data ?: return@withContext null
            BitmapFactory
                .decodeByteArray(bytes, 0, bytes.size)
                ?.asImageBitmap()
        }
    }
}
