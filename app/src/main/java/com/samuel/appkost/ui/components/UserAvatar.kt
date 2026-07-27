package com.samuel.appkost.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.samuel.appkost.data.entity.User

fun isUrlOrFilePath(str: String?): Boolean {
    if (str.isNullOrBlank()) return false
    if (str.startsWith("data:") || str.startsWith("/9j/") || str.startsWith("iVBORw0KG") || str.startsWith("UklGR")) {
        return false
    }
    if (str.startsWith("http://") || str.startsWith("https://") || 
        str.startsWith("file://") || str.startsWith("file:/") || 
        str.startsWith("content://")) {
        return true
    }
    if (str.startsWith("/data/") || str.startsWith("/storage/") || str.startsWith("/sdcard/") || str.startsWith("/mnt/")) {
        return true
    }
    return false
}

@Composable
fun UserAvatar(
    user: User? = null,
    photoUrlOrBase64: String? = null,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    fontSize: TextUnit = 16.sp,
    onClick: (() -> Unit)? = null
) {
    val rawPic = user?.profilePicBase64?.takeIf { it.isNotBlank() }
        ?: user?.photoUrl?.takeIf { it.isNotBlank() }
        ?: photoUrlOrBase64?.takeIf { it.isNotBlank() }
    
    val isUrlOrPath = remember(rawPic) {
        isUrlOrFilePath(rawPic)
    }

    val decodedBitmap = remember(rawPic, isUrlOrPath) {
        if (!rawPic.isNullOrEmpty() && !isUrlOrPath) {
            try {
                val cleanBase64 = if (rawPic.contains(",")) rawPic.substringAfter(",") else rawPic
                val decodedBytes = Base64.decode(cleanBase64, Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            } catch (e: Exception) {
                try {
                    val cleanBase64 = if (rawPic.contains(",")) rawPic.substringAfter(",") else rawPic
                    val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                } catch (ex: Exception) {
                    null
                }
            }
        } else null
    }

    val clickModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(clickModifier)
            .background(
                Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8)))
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isUrlOrPath && !rawPic.isNullOrEmpty()) {
            AsyncImage(
                model = rawPic,
                contentDescription = "Foto $name",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = "Foto $name",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = (name.ifBlank { "U" }).take(1).uppercase(),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize
            )
        }
    }
}
