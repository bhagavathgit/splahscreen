package com.example.reface

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.reface.ml.FaceSwapProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RefaceViewModel : ViewModel() {

    fun swapFaces(
        context: Context,
        source: Uri,
        target: Uri,
        onResult: (Bitmap?) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                val sourceBitmap = decodeBitmap(context, source)
                val targetBitmap = decodeBitmap(context, target)
                if (sourceBitmap == null || targetBitmap == null) return@withContext null
                FaceSwapProcessor.swap(sourceBitmap, targetBitmap)
            }
            onResult(result)
        }
    }

    private fun decodeBitmap(context: Context, uri: Uri): Bitmap? {
        return context.contentResolver.openInputStream(uri)?.use { input ->
            val bytes = input.readBytes()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }
}
