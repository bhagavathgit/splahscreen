package com.example.reface.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

object FaceSwapProcessor {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .enableTracking()
        .build()

    fun swap(source: Bitmap, target: Bitmap): Bitmap? {
        val detector = FaceDetection.getClient(options)
        val sourceImage = InputImage.fromBitmap(source, 0)
        val targetImage = InputImage.fromBitmap(target, 0)

        val sourceFaces = com.google.android.gms.tasks.Tasks.await(detector.process(sourceImage))
        val targetFaces = com.google.android.gms.tasks.Tasks.await(detector.process(targetImage))

        if (sourceFaces.isEmpty() || targetFaces.isEmpty()) return null

        val sourceFace = sourceFaces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null
        val targetFace = targetFaces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null

        // Crop source face region with a soft mask
        val srcBox = sourceFace.boundingBox
        val srcFaceBmp = Bitmap.createBitmap(
            source,
            srcBox.left.coerceAtLeast(0),
            srcBox.top.coerceAtLeast(0),
            srcBox.width().coerceAtMost(source.width - srcBox.left.coerceAtLeast(0)),
            srcBox.height().coerceAtMost(source.height - srcBox.top.coerceAtLeast(0))
        )

        // Estimate face angle from eyes to rotate
        val leftEye = sourceFace.getLandmark(com.google.mlkit.vision.face.FaceLandmark.LEFT_EYE)?.position
        val rightEye = sourceFace.getLandmark(com.google.mlkit.vision.face.FaceLandmark.RIGHT_EYE)?.position
        val srcAngle = if (leftEye != null && rightEye != null) atan2(
            (rightEye.y - leftEye.y), (rightEye.x - leftEye.x)
        ) else 0.0

        val tgtLeftEye = targetFace.getLandmark(com.google.mlkit.vision.face.FaceLandmark.LEFT_EYE)?.position
        val tgtRightEye = targetFace.getLandmark(com.google.mlkit.vision.face.FaceLandmark.RIGHT_EYE)?.position
        val tgtAngle = if (tgtLeftEye != null && tgtRightEye != null) atan2(
            (tgtRightEye.y - tgtLeftEye.y), (tgtRightEye.x - tgtLeftEye.x)
        ) else 0.0

        val angleDelta = Math.toDegrees((tgtAngle - srcAngle)).toFloat()

        // Scale to match target face box
        val tgtBox = targetFace.boundingBox
        val scaleX = tgtBox.width().toFloat() / srcFaceBmp.width
        val scaleY = tgtBox.height().toFloat() / srcFaceBmp.height

        val matrix = Matrix().apply {
            postRotate(angleDelta)
            postScale(scaleX, scaleY)
        }

        val transformedSrc = Bitmap.createBitmap(
            srcFaceBmp,
            0,
            0,
            srcFaceBmp.width,
            srcFaceBmp.height,
            matrix,
            true
        )

        val result = target.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        // Create soft oval mask roughly around face region
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }

        val overlay = Bitmap.createBitmap(result.width, result.height, Bitmap.Config.ARGB_8888)
        val overlayCanvas = Canvas(overlay)
        val pasteX = tgtBox.centerX() - transformedSrc.width / 2
        val pasteY = tgtBox.centerY() - transformedSrc.height / 2

        // Draw transformed face onto overlay
        overlayCanvas.drawBitmap(transformedSrc, pasteX.toFloat(), pasteY.toFloat(), null)

        // Build oval path as mask
        val oval = RectF(
            pasteX.toFloat(),
            pasteY.toFloat(),
            (pasteX + transformedSrc.width).toFloat(),
            (pasteY + transformedSrc.height).toFloat()
        )

        // Create a mask bitmap and fill oval white, background transparent
        val mask = Bitmap.createBitmap(result.width, result.height, Bitmap.Config.ARGB_8888)
        val maskCanvas = Canvas(mask)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        maskCanvas.drawOval(oval, fillPaint)

        // Feather edges by drawing semi-transparent stroke expanding outside
        val featherPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x22FFFFFF
            style = Paint.Style.STROKE
            strokeWidth = (transformedSrc.width.coerceAtMost(transformedSrc.height) * 0.12f)
        }
        maskCanvas.drawOval(oval, featherPaint)

        // Apply mask onto overlay (DST_IN keeps only intersection)
        overlayCanvas.drawBitmap(mask, 0f, 0f, maskPaint)

        // Composite masked overlay onto result
        canvas.drawBitmap(overlay, 0f, 0f, null)

        detector.close()
        return result
    }
}
