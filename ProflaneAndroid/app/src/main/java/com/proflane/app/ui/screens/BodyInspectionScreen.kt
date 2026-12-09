package com.proflane.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.proflane.app.data.BodyDefect
import com.proflane.app.data.BodyGuide
import com.proflane.app.data.BodyInspection
import com.proflane.app.data.PaintFinding
import com.proflane.app.ui.components.HairlineDivider
import com.proflane.app.ui.components.IconCircleButton
import com.proflane.app.ui.components.PrimaryButton
import com.proflane.app.ui.theme.ProflaneColors
import com.proflane.app.ui.theme.ProflaneType
import java.io.ByteArrayOutputStream

/**
 * AI body scan. The guide comes from the backend, the photo is uploaded per
 * panel, and the defects come back with boxes that are drawn over the photo.
 */
@Composable
fun BodyInspectionScreen(
    vehicleName: String,
    vin: String,
    photoRes: Int,
    guide: BodyGuide?,
    inspection: BodyInspection?,
    busy: Boolean,
    error: String?,
    onClose: () -> Unit,
    onLoadGuide: () -> Unit,
    onScan: (panel: String, image: ByteArray) -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current
    var panel by remember { mutableStateOf("Front") }

    val frame: ByteArray = remember(photoRes) {
        val bitmap = BitmapFactory.decodeResource(context.resources, photoRes)
        val out = ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        out.toByteArray()
    }

    LaunchedEffect(Unit) { onLoadGuide() }

    val panels = guide?.shots?.map { it.panel }?.takeIf { it.isNotEmpty() }
        ?: listOf("Front", "Hood", "Left", "Right", "Rear", "Roof")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProflaneColors.Surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconCircleButton(
                icon = Icons.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = onClose,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Body inspection",
                style = ProflaneType.labelMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ProflaneColors.ElectricBlue.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text("AI", style = ProflaneType.labelSm, color = ProflaneColors.PrimaryAction)
            }
        }

        Text(
            text = vehicleName,
            style = ProflaneType.headlineMd,
            color = ProflaneColors.OnSurface,
        )
        Text(
            text = vin,
            style = ProflaneType.monoMd,
            color = ProflaneColors.OnSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (inspection == null) {
            GuidanceSection(
                guide = guide,
                panel = panel,
                onPanel = { panel = it },
                panels = panels,
                frame = frame,
                busy = busy,
                error = error,
                onScan = onScan,
            )
        } else {
            ResultSection(inspection = inspection, frame = frame, onReset = onReset)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

/* --------------------------------- guide --------------------------------- */

@Composable
private fun GuidanceSection(
    guide: BodyGuide?,
    panel: String,
    panels: List<String>,
    onPanel: (String) -> Unit,
    frame: ByteArray,
    busy: Boolean,
    error: String?,
    onScan: (panel: String, image: ByteArray) -> Unit,
) {
    Text(
        text = "Scan the paint and the body",
        style = ProflaneType.headlineLg,
        color = ProflaneColors.OnSurface,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "One panel per photo. The model marks dents, scratches and paint repair.",
        style = ProflaneType.bodyMd,
        color = ProflaneColors.OnSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(20.dp))

    GuideCard(title = "Lighting") {
        (guide?.lighting ?: FALLBACK_LIGHT).forEachIndexed { index, rule ->
            NumberedLine(number = "${index + 1}", text = rule)
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    GuideCard(title = "Do not shoot") {
        (guide?.avoid ?: FALLBACK_AVOID).forEach { rule ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("—", style = ProflaneType.bodyMd, color = ProflaneColors.OnSurfaceVariant)
                Text(rule, style = ProflaneType.bodyMd, color = ProflaneColors.OnSurfaceVariant)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    GuideCard(title = "Panels") {
        (guide?.shots ?: emptyList()).forEach { shot ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = shot.panel,
                        style = ProflaneType.labelMd,
                        color = ProflaneColors.OnSurface,
                    )
                    Text(
                        text = "${shot.distance} · ${shot.angle}",
                        style = ProflaneType.labelSm,
                        color = ProflaneColors.OnSurfaceVariant,
                    )
                }
                Text(
                    text = shot.hint,
                    style = ProflaneType.labelSm,
                    color = ProflaneColors.OnSurfaceVariant,
                )
            }
        }
        if (guide == null) {
            Text(
                text = "Loading the camera guide…",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        text = "Which panel?",
        style = ProflaneType.labelMd,
        color = ProflaneColors.OnSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        panels.forEach { name ->
            val active = name == panel
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (active) ProflaneColors.OnSurface else ProflaneColors.SurfaceContainer,
                    )
                    .clickable(role = Role.RadioButton) { onPanel(name) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = name,
                    style = ProflaneType.labelMd,
                    color = if (active) ProflaneColors.Surface else ProflaneColors.OnSurfaceVariant,
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    if (error != null) {
        Text(
            text = error,
            style = ProflaneType.labelSm,
            color = ProflaneColors.Error,
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    PrimaryButton(
        label = if (busy) "Reading the panel…" else "Scan $panel panel",
        onClick = { if (!busy) onScan(panel, frame) },
    )
}

@Composable
private fun GuideCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.SurfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = ProflaneType.labelMd,
            color = ProflaneColors.OnSurface,
        )
        content()
    }
}

@Composable
private fun NumberedLine(number: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = number,
            style = ProflaneType.labelSm,
            color = ProflaneColors.PrimaryAction,
            modifier = Modifier.width(14.dp),
        )
        Text(text = text, style = ProflaneType.bodyMd, color = ProflaneColors.OnSurfaceVariant)
    }
}

/* --------------------------------- result -------------------------------- */

@Composable
private fun ResultSection(
    inspection: BodyInspection,
    frame: ByteArray,
    onReset: () -> Unit,
) {
    AnnotatedPhoto(image = frame, defects = inspection.defects)

    Spacer(modifier = Modifier.height(16.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = inspection.panel + " panel",
                style = ProflaneType.labelMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Text(
                text = "${inspection.defects.size} mark${if (inspection.defects.size == 1) "" else "s"}",
                style = ProflaneType.headlineMd,
                color = ProflaneColors.OnSurface,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "Body score",
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
            Text(
                text = "${inspection.score} / 100",
                style = ProflaneType.headlineLg,
                color = if (inspection.score >= 85) ProflaneColors.Success
                else if (inspection.score >= 70) ProflaneColors.Warning
                else ProflaneColors.Error,
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = inspection.summary,
        style = ProflaneType.bodyMd,
        color = ProflaneColors.OnSurfaceVariant,
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill(
            text = if (inspection.provider == "vision") "AI vision model" else "Demo model",
            color = if (inspection.provider == "vision") ProflaneColors.Success
            else ProflaneColors.OnSurfaceVariant,
        )
        Pill(
            text = "Light ${inspection.lighting.score} · ${inspection.lighting.level}",
            color = lightingColor(inspection.lighting.level),
        )
        if (inspection.retake) Pill(text = "Retake", color = ProflaneColors.Error)
    }

    Spacer(modifier = Modifier.height(20.dp))

    GuideCard(title = "Lighting check") {
        val lighting = inspection.lighting
        if (lighting.issues.isEmpty() && lighting.advice.isEmpty()) {
            Text(
                text = "Light is even. The result is reliable.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
        lighting.issues.forEach { Text("• $it", style = ProflaneType.bodyMd, color = ProflaneColors.Warning) }
        lighting.advice.forEach { Text(it, style = ProflaneType.bodyMd, color = ProflaneColors.OnSurfaceVariant) }
    }

    Spacer(modifier = Modifier.height(12.dp))

    GuideCard(title = "Marks on this panel") {
        if (inspection.defects.isEmpty()) {
            Text(
                text = "No damage found on this panel in this light.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.Success,
            )
        }
        inspection.defects.forEachIndexed { index, defect ->
            DefectRow(index = index + 1, defect = defect)
            if (index != inspection.defects.lastIndex) {
                HairlineDivider(color = ProflaneColors.Outline)
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    GuideCard(title = "Paint match") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${inspection.paintMatch}% factory match",
                style = ProflaneType.labelMd,
                color = if (inspection.paintMatch >= 90) ProflaneColors.Success
                else ProflaneColors.Warning,
            )
            Text(
                text = "${inspection.paintFindings.size} paint mark${if (inspection.paintFindings.size == 1) "" else "s"}",
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
        inspection.paintFindings.forEach { finding -> PaintRow(finding) }
        if (inspection.paintFindings.isEmpty()) {
            Text(
                text = "Even texture and colour. No overspray or blend line seen.",
                style = ProflaneType.bodyMd,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    PrimaryButton(label = "Scan another panel", onClick = onReset)
}

@Composable
private fun DefectRow(index: Int, defect: BodyDefect) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(severityColor(defect.severity)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$index",
                style = ProflaneType.labelSm,
                color = Color.White,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = defect.type,
                    style = ProflaneType.labelMd,
                    color = ProflaneColors.OnSurface,
                )
                Text(
                    text = "${defect.severity} · ${(defect.confidence * 100).toInt()}%",
                    style = ProflaneType.labelSm,
                    color = severityColor(defect.severity),
                )
            }
            Text(
                text = defect.note,
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaintRow(finding: PaintFinding) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = finding.verdict.replaceFirstChar { it.uppercase() },
                style = ProflaneType.labelMd,
                color = if (finding.verdict == "original") ProflaneColors.Success
                else ProflaneColors.Warning,
            )
            Text(
                text = "${(finding.confidence * 100).toInt()}% sure",
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
        if (finding.note.isNotBlank()) {
            Text(
                text = finding.note,
                style = ProflaneType.labelSm,
                color = ProflaneColors.OnSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text = text, style = ProflaneType.labelSm, color = color)
    }
}

/* ------------------------------ photo overlay ---------------------------- */

@Composable
private fun AnnotatedPhoto(image: ByteArray, defects: List<BodyDefect>) {
    val bitmap = remember(image) {
        BitmapFactory.decodeByteArray(image, 0, image.size)?.asImageBitmap()
    }
    val ratio = bitmap?.let { it.width.toFloat() / it.height.toFloat() } ?: (4f / 3f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(16.dp))
            .background(ProflaneColors.DarkSurface),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Scanned panel with defect marks",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.dp.toPx()
            val labelPaint = android.graphics.Paint().apply {
                isAntiAlias = true
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = 11.dp.toPx()
            }
            defects.forEachIndexed { index, defect ->
                val color = severityColor(defect.severity)
                val left = defect.box.x * size.width
                val top = defect.box.y * size.height
                val width = defect.box.w * size.width
                val height = defect.box.h * size.height

                drawRoundRect(
                    color = color,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = stroke),
                )

                val radius = 9.dp.toPx()
                drawCircle(color = color, radius = radius, center = Offset(left + radius, top + radius))
                labelPaint.color = color.toArgb()
                val textColor = Color.White.toArgb()
                labelPaint.color = textColor
                drawContext.canvas.nativeCanvas.drawText(
                    "${index + 1}",
                    left + radius,
                    top + radius + 4.dp.toPx(),
                    labelPaint,
                )
            }
        }
    }
}

/* --------------------------------- helpers ------------------------------- */

private val FALLBACK_LIGHT = listOf(
    "Shoot in soft daylight or open shade. Cloudy light shows dents best.",
    "Keep the light low and across the panel so waves and dents show.",
    "Fill the frame with one panel. Do not crop or zoom.",
)

private val FALLBACK_AVOID = listOf(
    "Direct noon sun",
    "Night shots with the phone flash only",
)

private fun severityColor(severity: String): Color = when (severity) {
    "major" -> ProflaneColors.Error
    "moderate" -> ProflaneColors.Warning
    else -> ProflaneColors.ElectricBlue
}

private fun lightingColor(level: String): Color = when (level) {
    "good" -> ProflaneColors.Success
    "poor" -> ProflaneColors.Error
    else -> ProflaneColors.Warning
}
