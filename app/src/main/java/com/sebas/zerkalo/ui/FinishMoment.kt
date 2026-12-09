package com.sebas.zerkalo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sebas.zerkalo.data.Stamps
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Papel del pasaporte, igual en cualquier tema (como en la pantalla Sellos)
private val Paper = Color(0xFFF4ECDC)
private val PaperInk = Color(0xFF2E231D)
private val PaperSoft = Color(0xFF6E5E50)
private val Vermilion = Color(0xFFA3402A)

/**
 * Al llegar a las últimas páginas: ¿lo terminaste o solo estabas mirando?
 * Así el sello se gana de verdad y no se pierde por un final con notas o apéndices.
 */
@Composable
fun AskFinishedSheet(onYes: () -> Unit, onNo: () -> Unit) {
    val p = LocalPalette.current
    ModalBottomSheet(onDismissRequest = onNo, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = p.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Hanko("読", 84.dp, ghost = true)
            Text("¿Terminaste el libro?", style = Type.title, color = p.text, modifier = Modifier.padding(top = 16.dp))
            Text(
                "Llegaste a las últimas páginas. Si lo leíste completo, su sello va a tu pasaporte.",
                style = Type.ui, color = p.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp),
            )
            PillButton("Sí, lo terminé", onYes, Modifier.fillMaxWidth(), accent = true)
            Spacer(Modifier.height(8.dp))
            PillButton("Solo estaba mirando", onNo, Modifier.fillMaxWidth(), ghost = true)
        }
    }
}

/**
 * El momento del sello: el hanko cae sobre el papel, golpe suave, la tinta se abre en un anillo
 * y aparece lo que ganaste. Un premio callado, como un sello de templo.
 */
@Composable
fun StampCeremony(stamp: Stamps.BookStamp?, onClose: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(2.4f) }
    val tilt = remember { Animatable(-16f) }
    val shown = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(250)
        launch { shown.animateTo(1f, tween(260)) }
        launch { tilt.animateTo(-4f, tween(520, easing = FastOutSlowInEasing)) }
        scale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        // Golpe del sello
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        launch { scale.animateTo(1.04f, tween(90)); scale.animateTo(1f, tween(160)) }
        launch { ring.animateTo(1f, tween(900, easing = LinearOutSlowInEasing)) }
        delay(280)
        text.animateTo(1f, tween(500))
    }
    val ink = stamp?.ink ?: Stamps.INKS[0]
    val inkColor = stamp?.wax?.firstOrNull()?.let { Color(it) } ?: Color(ink.light)
    val newInk = stamp != null && stamp.n > 1 && stamp.n == ink.from
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Paper), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    (if (stamp?.wax != null) "Sello de cera" else "Nuevo sello").uppercase(),
                    style = Type.uiSmall.copy(fontSize = 11.sp, letterSpacing = 3.sp), color = Vermilion, modifier = Modifier.alpha(text.value),
                )
                Box(Modifier.padding(vertical = 28.dp).size(220.dp), contentAlignment = Alignment.Center) {
                    // Anillo de tinta que se abre al golpe
                    Canvas(Modifier.size(220.dp)) {
                        val r = ring.value
                        if (r > 0f && r < 1f) drawCircle(inkColor.copy(alpha = 0.35f * (1f - r)), radius = size.minDimension * (0.32f + 0.2f * r), style = Stroke(width = 10f * (1f - r) + 1f))
                    }
                    Box(Modifier.alpha(shown.value).scale(scale.value).rotate(tilt.value + 4f)) {
                        if (stamp != null) Hanko(stamp.kanji, 150.dp, ink = stamp.ink, wax = stamp.wax, tilt = -4f, seed = stamp.book.id.hashCode())
                        else Hanko("読", 150.dp, tilt = -4f)
                    }
                }
                Column(Modifier.alpha(text.value), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Terminaste", style = Type.ui, color = PaperSoft)
                    Text(stamp?.book?.title ?: "el libro", style = Type.title.copy(fontSize = 24.sp), color = PaperInk, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 2.dp))
                    if (stamp != null) {
                        Text(
                            "libro nº ${stamp.n} · ${stamp.kanji} ${stamp.genre}",
                            style = Type.ui, color = PaperSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
                        )
                        Text(
                            when {
                                stamp.wax != null -> "Salió de cera, con los colores de su portada. Uno de cada diez libros, y nunca se repite."
                                newInk -> "Tu tinta cambia: desde hoy sellas en ${ink.name}."
                                else -> "En tinta ${ink.name}."
                            },
                            style = Type.ui, color = if (stamp.wax != null || newInk) Vermilion else PaperSoft, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        "Guardar en mi pasaporte", style = Type.ui, color = Paper, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 30.dp).width(260.dp).clip(RoundedCornerShape(22.dp)).background(PaperInk)
                            .clickable(onClick = onClose).padding(vertical = 13.dp),
                    )
                }
            }
        }
    }
}

