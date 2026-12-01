package com.manara.studyorganizer.exercises

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.manara.studyorganizer.R
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.manara.studyorganizer.ui.theme.Emerald400
import com.manara.studyorganizer.ui.theme.Emerald500
import com.manara.studyorganizer.ui.theme.Indigo950
import com.manara.studyorganizer.ui.theme.Purple300
import com.manara.studyorganizer.ui.theme.Purple500
import com.manara.studyorganizer.ui.theme.Purple700
import com.manara.studyorganizer.ui.theme.Purple950
import com.manara.studyorganizer.ui.theme.White
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
}

data class RigPose(
    val pelvisY: Float = 0.86f,
    val pelvisZ: Float = 0f,
    val torsoPitch: Float = 0f, // deg: + leans forward, 90 = prone horizontal, -90 = supine lying
    val torsoYaw: Float = 0f,
    val lShoulderPitch: Float = 5f,
    val lShoulderAbduct: Float = 12f,
    val lElbowFlex: Float = 12f,
    val rShoulderPitch: Float = 5f,
    val rShoulderAbduct: Float = 12f,
    val rElbowFlex: Float = 12f,
    val lHipFlex: Float = 0f,
    val lHipAbduct: Float = 6f,
    val lKneeFlex: Float = 4f,
    val rHipFlex: Float = 0f,
    val rHipAbduct: Float = 6f,
    val rKneeFlex: Float = 4f
)

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

fun lerpPose(a: RigPose, b: RigPose, t: Float): RigPose = RigPose(
    pelvisY = lerp(a.pelvisY, b.pelvisY, t),
    pelvisZ = lerp(a.pelvisZ, b.pelvisZ, t),
    torsoPitch = lerp(a.torsoPitch, b.torsoPitch, t),
    torsoYaw = lerp(a.torsoYaw, b.torsoYaw, t),
    lShoulderPitch = lerp(a.lShoulderPitch, b.lShoulderPitch, t),
    lShoulderAbduct = lerp(a.lShoulderAbduct, b.lShoulderAbduct, t),
    lElbowFlex = lerp(a.lElbowFlex, b.lElbowFlex, t),
    rShoulderPitch = lerp(a.rShoulderPitch, b.rShoulderPitch, t),
    rShoulderAbduct = lerp(a.rShoulderAbduct, b.rShoulderAbduct, t),
    rElbowFlex = lerp(a.rElbowFlex, b.rElbowFlex, t),
    lHipFlex = lerp(a.lHipFlex, b.lHipFlex, t),
    lHipAbduct = lerp(a.lHipAbduct, b.lHipAbduct, t),
    lKneeFlex = lerp(a.lKneeFlex, b.lKneeFlex, t),
    rHipFlex = lerp(a.rHipFlex, b.rHipFlex, t),
    rHipAbduct = lerp(a.rHipAbduct, b.rHipAbduct, t),
    rKneeFlex = lerp(a.rKneeFlex, b.rKneeFlex, t)
)

object PoseLibrary {
    fun getPosePair(pose3d: String): Pair<RigPose, RigPose> {
        return when (pose3d) {
            "SQUAT" -> RigPose(
                pelvisY = 0.88f, torsoPitch = 5f, lShoulderPitch = 20f, rShoulderPitch = 20f
            ) to RigPose(
                pelvisY = 0.50f, pelvisZ = -0.10f, torsoPitch = 30f,
                lShoulderPitch = 85f, rShoulderPitch = 85f,
                lHipFlex = 95f, rHipFlex = 95f, lKneeFlex = 105f, rKneeFlex = 105f,
                lHipAbduct = 14f, rHipAbduct = 14f
            )

            "PUSHUP" -> RigPose(
                pelvisY = 0.38f, torsoPitch = 78f,
                lShoulderPitch = 82f, rShoulderPitch = 82f, lShoulderAbduct = 18f, rShoulderAbduct = 18f,
                lElbowFlex = 5f, rElbowFlex = 5f, lHipFlex = -75f, rHipFlex = -75f
            ) to RigPose(
                pelvisY = 0.20f, torsoPitch = 86f,
                lShoulderPitch = 25f, rShoulderPitch = 25f, lShoulderAbduct = 55f, rShoulderAbduct = 55f,
                lElbowFlex = 95f, rElbowFlex = 95f, lHipFlex = -84f, rHipFlex = -84f
            )

            "PLANK" -> RigPose(
                pelvisY = 0.34f, torsoPitch = 82f,
                lShoulderPitch = 82f, rShoulderPitch = 82f, lElbowFlex = 75f, rElbowFlex = 75f,
                lHipFlex = -80f, rHipFlex = -80f, lKneeFlex = 5f, rKneeFlex = 5f
            ) to RigPose(
                pelvisY = 0.36f, torsoPitch = 80f,
                lShoulderPitch = 82f, rShoulderPitch = 82f, lElbowFlex = 75f, rElbowFlex = 75f,
                lHipFlex = -20f, rHipFlex = -80f, lKneeFlex = 70f, rKneeFlex = 5f
            )

            "SITUP_CRUNCH" -> RigPose(
                pelvisY = 0.14f, torsoPitch = -86f,
                lShoulderPitch = 140f, rShoulderPitch = 140f, lElbowFlex = 110f, rElbowFlex = 110f,
                lHipFlex = 70f, rHipFlex = 70f, lKneeFlex = 95f, rKneeFlex = 95f
            ) to RigPose(
                pelvisY = 0.16f, torsoPitch = -25f,
                lShoulderPitch = 135f, rShoulderPitch = 135f, lElbowFlex = 110f, rElbowFlex = 110f,
                lHipFlex = 85f, rHipFlex = 85f, lKneeFlex = 95f, rKneeFlex = 95f
            )

            "LEG_RAISE" -> RigPose(
                pelvisY = 0.14f, torsoPitch = -88f,
                lShoulderPitch = -10f, rShoulderPitch = -10f,
                lHipFlex = 5f, rHipFlex = 5f, lKneeFlex = 4f, rKneeFlex = 4f
            ) to RigPose(
                pelvisY = 0.14f, torsoPitch = -88f,
                lShoulderPitch = -10f, rShoulderPitch = -10f,
                lHipFlex = 88f, rHipFlex = 88f, lKneeFlex = 6f, rKneeFlex = 6f
            )

            "JUMPING_JACK" -> RigPose(
                pelvisY = 0.88f, lShoulderAbduct = 8f, rShoulderAbduct = 8f, lHipAbduct = 5f, rHipAbduct = 5f
            ) to RigPose(
                pelvisY = 1.00f, lShoulderAbduct = 155f, rShoulderAbduct = 155f, lElbowFlex = 15f, rElbowFlex = 15f,
                lHipAbduct = 28f, rHipAbduct = 28f, lKneeFlex = 12f, rKneeFlex = 12f
            )

            "LUNGE" -> RigPose(
                pelvisY = 0.88f, lHipFlex = 8f, rHipFlex = -5f
            ) to RigPose(
                pelvisY = 0.56f, torsoPitch = 8f,
                lHipFlex = 85f, lKneeFlex = 90f,
                rHipFlex = -25f, rKneeFlex = 85f,
                lShoulderPitch = 25f, rShoulderPitch = 25f, lElbowFlex = 45f, rElbowFlex = 45f
            )

            "GLUTE_BRIDGE" -> RigPose(
                pelvisY = 0.14f, torsoPitch = -86f, lHipFlex = 65f, rHipFlex = 65f, lKneeFlex = 100f, rKneeFlex = 100f
            ) to RigPose(
                pelvisY = 0.36f, torsoPitch = -62f, lHipFlex = 25f, rHipFlex = 25f, lKneeFlex = 85f, rKneeFlex = 85f
            )

            "SHOULDER_PRESS" -> RigPose(
                pelvisY = 0.88f, lShoulderAbduct = 75f, rShoulderAbduct = 75f, lElbowFlex = 95f, rElbowFlex = 95f
            ) to RigPose(
                pelvisY = 0.88f, lShoulderAbduct = 165f, rShoulderAbduct = 165f, lElbowFlex = 8f, rElbowFlex = 8f
            )

            "LATERAL_RAISE" -> RigPose(
                pelvisY = 0.88f, lShoulderAbduct = 10f, rShoulderAbduct = 10f, lElbowFlex = 15f, rElbowFlex = 15f
            ) to RigPose(
                pelvisY = 0.88f, lShoulderAbduct = 92f, rShoulderAbduct = 92f, lElbowFlex = 18f, rElbowFlex = 18f
            )

            "BICEP_CURL" -> RigPose(
                pelvisY = 0.88f, lShoulderPitch = 6f, rShoulderPitch = 6f, lElbowFlex = 10f, rElbowFlex = 10f
            ) to RigPose(
                pelvisY = 0.88f, lShoulderPitch = 14f, rShoulderPitch = 14f, lElbowFlex = 128f, rElbowFlex = 128f
            )

            "TRICEP_DIP" -> RigPose(
                pelvisY = 0.56f, torsoPitch = 10f, lShoulderPitch = -35f, rShoulderPitch = -35f,
                lElbowFlex = 15f, rElbowFlex = 15f, lHipFlex = 75f, rHipFlex = 75f, lKneeFlex = 85f, rKneeFlex = 85f
            ) to RigPose(
                pelvisY = 0.36f, torsoPitch = 14f, lShoulderPitch = -55f, rShoulderPitch = -55f,
                lElbowFlex = 95f, rElbowFlex = 95f, lHipFlex = 80f, rHipFlex = 80f, lKneeFlex = 85f, rKneeFlex = 85f
            )

            "ROW" -> RigPose(
                pelvisY = 0.82f, torsoPitch = 48f, lHipFlex = 42f, rHipFlex = 42f, lKneeFlex = 24f, rKneeFlex = 24f,
                lShoulderPitch = 45f, rShoulderPitch = 45f, lElbowFlex = 10f, rElbowFlex = 10f
            ) to RigPose(
                pelvisY = 0.82f, torsoPitch = 48f, lHipFlex = 42f, rHipFlex = 42f, lKneeFlex = 24f, rKneeFlex = 24f,
                lShoulderPitch = -20f, rShoulderPitch = -20f, lElbowFlex = 95f, rElbowFlex = 95f
            )

            "PULL_UP" -> RigPose(
                pelvisY = 0.96f, lShoulderPitch = 165f, rShoulderPitch = 165f, lShoulderAbduct = 28f, rShoulderAbduct = 28f,
                lElbowFlex = 8f, rElbowFlex = 8f, lKneeFlex = 25f, rKneeFlex = 25f
            ) to RigPose(
                pelvisY = 1.24f, lShoulderPitch = 45f, rShoulderPitch = 45f, lShoulderAbduct = 45f, rShoulderAbduct = 45f,
                lElbowFlex = 125f, rElbowFlex = 125f, lKneeFlex = 40f, rKneeFlex = 40f
            )

            "DEADLIFT" -> RigPose(
                pelvisY = 0.82f, torsoPitch = 58f, lHipFlex = 58f, rHipFlex = 58f, lKneeFlex = 26f, rKneeFlex = 26f,
                lShoulderPitch = 55f, rShoulderPitch = 55f
            ) to RigPose(
                pelvisY = 0.88f, torsoPitch = 0f, lHipFlex = 0f, rHipFlex = 0f, lKneeFlex = 4f, rKneeFlex = 4f,
                lShoulderPitch = 5f, rShoulderPitch = 5f
            )

            "CHEST_PRESS" -> RigPose(
                pelvisY = 0.36f, torsoPitch = -86f, lShoulderPitch = 85f, rShoulderPitch = 85f,
                lShoulderAbduct = 50f, rShoulderAbduct = 50f, lElbowFlex = 95f, rElbowFlex = 95f,
                lHipFlex = 75f, rHipFlex = 75f, lKneeFlex = 95f, rKneeFlex = 95f
            ) to RigPose(
                pelvisY = 0.36f, torsoPitch = -86f, lShoulderPitch = 92f, rShoulderPitch = 92f,
                lShoulderAbduct = 10f, rShoulderAbduct = 10f, lElbowFlex = 8f, rElbowFlex = 8f,
                lHipFlex = 75f, rHipFlex = 75f, lKneeFlex = 95f, rKneeFlex = 95f
            )

            "CALF_RAISE" -> RigPose(
                pelvisY = 0.86f
            ) to RigPose(
                pelvisY = 0.96f, lKneeFlex = 2f, rKneeFlex = 2f
            )

            else -> RigPose(
                pelvisY = 0.88f, torsoYaw = -22f, lShoulderAbduct = 35f, rShoulderAbduct = 35f
            ) to RigPose(
                pelvisY = 0.88f, torsoYaw = 22f, lShoulderAbduct = 35f, rShoulderAbduct = 35f
            )
        }
    }
}

private data class RenderBone(
    val p1: Vec3,
    val p2: Vec3,
    val radius: Float,
    val color: Color
)

private sealed class DrawItem(val z: Float)
private class BoneItem(val b: RenderBone, val p1: Offset, val p2: Offset, z: Float) : DrawItem(z)
private class HeadItem(val center: Offset, val r: Float, z: Float) : DrawItem(z)

private fun rotX(v: Vec3, deg: Float): Vec3 {
    val r = deg * (PI / 180.0).toFloat()
    val c = cos(r); val s = sin(r)
    return Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)
}

private fun rotY(v: Vec3, deg: Float): Vec3 {
    val r = deg * (PI / 180.0).toFloat()
    val c = cos(r); val s = sin(r)
    return Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
}

private fun rotZ(v: Vec3, deg: Float): Vec3 {
    val r = deg * (PI / 180.0).toFloat()
    val c = cos(r); val s = sin(r)
    return Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)
}

private fun buildArticulatedBones(pose: RigPose): Pair<List<RenderBone>, Vec3> {
    val pelvis = Vec3(0f, pose.pelvisY, pose.pelvisZ)

    fun torsoTransform(v: Vec3): Vec3 = rotX(rotY(v, pose.torsoYaw), pose.torsoPitch) + pelvis

    val spineMid = torsoTransform(Vec3(0f, 0.24f, 0f))
    val chest = torsoTransform(Vec3(0f, 0.45f, 0f))
    val neck = torsoTransform(Vec3(0f, 0.53f, 0f))
    val head = torsoTransform(Vec3(0f, 0.65f, 0f))

    val lShoulder = torsoTransform(Vec3(-0.20f, 0.44f, 0f))
    val rShoulder = torsoTransform(Vec3(0.20f, 0.44f, 0f))

    // Left arm
    val lUpperRot = rotX(rotZ(Vec3(0f, -0.26f, 0f), -pose.lShoulderAbduct), pose.lShoulderPitch)
    val lElbow = lShoulder + rotX(rotY(lUpperRot, pose.torsoYaw), pose.torsoPitch)
    val lForeDir = rotX(rotZ(Vec3(0f, -0.24f, 0f), -pose.lShoulderAbduct), pose.lShoulderPitch + pose.lElbowFlex)
    val lHand = lElbow + rotX(rotY(lForeDir, pose.torsoYaw), pose.torsoPitch)

    // Right arm
    val rUpperRot = rotX(rotZ(Vec3(0f, -0.26f, 0f), pose.rShoulderAbduct), pose.rShoulderPitch)
    val rElbow = rShoulder + rotX(rotY(rUpperRot, pose.torsoYaw), pose.torsoPitch)
    val rForeDir = rotX(rotZ(Vec3(0f, -0.24f, 0f), pose.rShoulderAbduct), pose.rShoulderPitch + pose.rElbowFlex)
    val rHand = rElbow + rotX(rotY(rForeDir, pose.torsoYaw), pose.torsoPitch)

    // Hips
    val lHip = pelvis + Vec3(-0.11f, -0.02f, 0f)
    val rHip = pelvis + Vec3(0.11f, -0.02f, 0f)

    // Left leg
    val lThighDir = rotX(rotZ(Vec3(0f, -0.39f, 0f), -pose.lHipAbduct), pose.lHipFlex)
    val lKnee = lHip + lThighDir
    val lShinDir = rotX(rotZ(Vec3(0f, -0.37f, 0f), -pose.lHipAbduct), pose.lHipFlex - pose.lKneeFlex)
    val lFoot = lKnee + lShinDir

    // Right leg
    val rThighDir = rotX(rotZ(Vec3(0f, -0.39f, 0f), pose.rHipAbduct), pose.rHipFlex)
    val rKnee = rHip + rThighDir
    val rShinDir = rotX(rotZ(Vec3(0f, -0.37f, 0f), pose.rHipAbduct), pose.rHipFlex - pose.rKneeFlex)
    val rFoot = rKnee + rShinDir

    val torsoCol = Purple500
    val limbCol = Purple300
    val accentCol = Emerald400

    val bones = listOf(
        RenderBone(pelvis, spineMid, 16f, torsoCol),
        RenderBone(spineMid, chest, 20f, torsoCol),
        RenderBone(lShoulder, rShoulder, 13f, torsoCol),
        RenderBone(lHip, rHip, 13f, torsoCol),
        RenderBone(chest, neck, 9f, limbCol),
        RenderBone(lShoulder, lElbow, 10f, accentCol),
        RenderBone(lElbow, lHand, 8.5f, limbCol),
        RenderBone(rShoulder, rElbow, 10f, accentCol),
        RenderBone(rElbow, rHand, 8.5f, limbCol),
        RenderBone(lHip, lKnee, 12.5f, accentCol),
        RenderBone(lKnee, lFoot, 10f, limbCol),
        RenderBone(rHip, rKnee, 12.5f, accentCol),
        RenderBone(rKnee, rFoot, 10f, limbCol)
    )
    return bones to head
}

@Composable
fun Humanoid3DViewport(
    pose3d: String,
    isPlaying: Boolean,
    speedMultiplier: Float,
    onRepCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var yawDeg by remember { mutableFloatStateOf(25f) } // slight 3/4 view by default
    var pitchDeg by remember { mutableFloatStateOf(-12f) }
    var zoom by remember { mutableFloatStateOf(1.05f) }
    var phase by remember(pose3d) { mutableFloatStateOf(0f) }

    val (startPose, endPose) = remember(pose3d) { PoseLibrary.getPosePair(pose3d) }

    LaunchedEffect(isPlaying, speedMultiplier, pose3d) {
        if (!isPlaying) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceAtMost(0.1f)
                    val prev = phase
                    val next = prev + dt * 0.55f * speedMultiplier
                    if (next >= 1f) {
                        phase = next - 1f
                        onRepCompleted()
                    } else {
                        phase = next
                    }
                }
                lastNs = ns
            }
        }
    }

    // Smooth 0 -> 1 -> 0 oscillation per rep
    val t = ((1f - cos(phase * 2f * PI.toFloat())) * 0.5f).coerceIn(0f, 1f)
    val currentPose = lerpPose(startPose, endPose, t)

    val drawQueue = remember { ArrayList<DrawItem>(32) }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Purple950, Indigo950)))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        yawDeg = (yawDeg + pan.x * 0.45f) % 360f
                        pitchDeg = (pitchDeg + pan.y * 0.30f).coerceIn(-60f, 35f)
                        zoom = (zoom * gestureZoom).coerceIn(0.65f, 2.2f)
                    }
                }
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.82f
            val baseScale = minOf(size.width, size.height) * 0.48f * zoom

            fun project(world: Vec3): Pair<Offset, Float> {
                val centered = Vec3(world.x, world.y - 0.62f, world.z)
                val cam = rotX(rotY(centered, yawDeg), pitchDeg)
                val dist = 3.2f - cam.z
                val factor = baseScale * (2.6f / dist.coerceAtLeast(0.8f))
                return Offset(cx + cam.x * factor, (size.height * 0.52f) - cam.y * factor) to cam.z
            }

            // Draw subtle 3D floor grid at y = 0.05f
            for (g in -3..3) {
                val gF = g * 0.28f
                val (a1, _) = project(Vec3(gF, 0.05f, -0.85f))
                val (a2, _) = project(Vec3(gF, 0.05f, 0.85f))
                drawLine(Color.White.copy(alpha = 0.08f), a1, a2, strokeWidth = 1.5f)
                val (b1, _) = project(Vec3(-0.85f, 0.05f, gF))
                val (b2, _) = project(Vec3(0.85f, 0.05f, gF))
                drawLine(Color.White.copy(alpha = 0.08f), b1, b2, strokeWidth = 1.5f)
            }

            val (bones, headPos) = buildArticulatedBones(currentPose)

            // Depth-sort all bones + head by Z (reusing pre-allocated list to avoid GC churn)
            drawQueue.clear()
            bones.forEach { b ->
                val (p1, z1) = project(b.p1)
                val (p2, z2) = project(b.p2)
                drawQueue.add(BoneItem(b, p1, p2, (z1 + z2) * 0.5f))
            }
            val (hOff, hz) = project(headPos)
            drawQueue.add(HeadItem(hOff, 18f * zoom, hz))

            drawQueue.sortBy { it.z } // farthest (lowest Z) first

            drawQueue.forEach { item ->
                when (item) {
                    is BoneItem -> {
                        val w = item.b.radius * zoom
                        drawLine(Color(0xFF1A0633), item.p1, item.p2, strokeWidth = w + 5f, cap = StrokeCap.Round)
                        drawLine(item.b.color, item.p1, item.p2, strokeWidth = w, cap = StrokeCap.Round)
                        drawCircle(Emerald500, radius = (w * 0.30f).coerceAtLeast(3f), center = item.p1)
                    }
                    is HeadItem -> {
                        drawCircle(Color(0xFF1A0633), radius = item.r + 3f, center = item.center)
                        drawCircle(White, radius = item.r, center = item.center)
                        drawCircle(Purple700, radius = item.r * 0.35f, center = item.center)
                    }
                }
            }
        }

        // Camera Angle Presets & Zoom Controls
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    stringResource(R.string.ex_view_front) to 0f,
                    stringResource(R.string.ex_view_side) to 90f,
                    stringResource(R.string.ex_view_back) to 180f
                ).forEach { (lbl, angle) ->
                    val sel = kotlin.math.abs(yawDeg - angle) < 20f
                    Surface(
                        shape = CircleShape,
                        color = if (sel) Emerald500 else Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.clickable { yawDeg = angle; pitchDeg = -10f }
                    ) {
                        Text(lbl, color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.clickable { zoom = (zoom + 0.2f).coerceAtMost(2.2f) }
                ) { Text("+", color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)) }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier.clickable { zoom = (zoom - 0.2f).coerceAtLeast(0.65f) }
                ) { Text("-", color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)) }
            }
        }
    }
}
