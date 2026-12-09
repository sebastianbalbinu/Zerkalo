package com.sebas.zerkalo.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sebas.zerkalo.data.Book
import com.sebas.zerkalo.data.Library
import com.sebas.zerkalo.data.Stamps
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Sellar un libro con cera: un sello hecho con los colores de su portada, para guardarlo como
 * favorito para siempre. Se elige el kanji, se ve cómo queda y se sella con un golpe.
 * Si el libro ya está sellado, muestra su sello (y deja romperlo, por si fue sin querer).
 */
@Composable
fun WaxSealSheet(book: Book, onClose: () -> Unit) {
    val p = LocalPalette.current
    val a = LocalActions.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val version by Stamps.version.collectAsState()
    val existing = remember(version) { Stamps.ownFor(book.id) }
    val coverWax by produceState<List<Int>>(emptyList(), book.cover) { value = Stamps.coverWax(book) }
    val wax = existing?.wax ?: coverWax
    var kanji by remember { mutableStateOf(existing?.kanji ?: Stamps.OWN_KANJI[0].first) }
    var breaking by remember { mutableStateOf(false) }
    var pressing by remember { mutableStateOf(false) }
    val press = remember { Animatable(1f) }

    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = p.surface) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Caption("Sello de cera", accent = true)
            Text(
                if (existing != null) "Sellado para siempre" else "Sella este libro",
                style = Type.title, color = p.text, modifier = Modifier.padding(top = 4.dp),
            )
            Text(book.title, style = Type.ui, color = p.text2, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
            // El sello, tal como va a quedar
            val shown = existing?.kanji ?: kanji
            if (wax.size >= 2) Hanko(shown, 140.dp, Modifier.padding(top = 22.dp).scale(press.value), wax = wax, tilt = -3f, seed = book.id.hashCode())
            else Hanko(shown, 140.dp, Modifier.padding(top = 22.dp), ghost = true)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                wax.forEach { c -> Spacer(Modifier.size(16.dp, 8.dp).clip(RoundedCornerShape(2.dp)).background(Color(c))) }
            }

            if (existing == null) {
                Text("Elige su kanji", style = Type.uiSmall, color = p.text2, modifier = Modifier.padding(top = 20.dp))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Stamps.OWN_KANJI.forEach { (k, name) ->
                        val on = k == kanji
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) p.accent.copy(alpha = 0.16f) else p.card.copy(alpha = 0.5f))
                                .clickable { kanji = k }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(k, style = Type.title.copy(fontSize = 20.sp), color = if (on) p.accent else p.text)
                            Text(name, style = Type.uiSmall.copy(fontSize = 9.5.sp), color = p.text2, maxLines = 1)
                        }
                    }
                }
                Text(
                    "Se hace con los colores de su portada y queda en tus Sellos para siempre, aunque quites el libro.",
                    style = Type.uiSmall, color = p.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 14.dp),
                )
                Spacer(Modifier.height(16.dp))
                PillButton("Sellar para siempre", {
                    if (pressing) return@PillButton
                    pressing = true
                    scope.launch {
                        // El golpe del sello
                        press.animateTo(1.12f, tween(160))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        Stamps.seal(book, kanji, wax)
                        Library.update(book.id) { it.copy(favorite = true) }
                        press.animateTo(1f, tween(220))
                        delay(450)
                        a.toast("Sellado. Está en tus Sellos")
                        onClose()
                    }
                }, Modifier.fillMaxWidth(), accent = true, enabled = wax.size >= 2 && !pressing)
            } else if (!breaking) {
                Text(
                    "Sellado el " + SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es")).format(Date(existing.at)) + ". Está en tus Sellos.",
                    style = Type.ui, color = p.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp),
                )
                Spacer(Modifier.height(18.dp))
                PillButton("Listo", onClose, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PillButton("Romper el sello", { breaking = true }, Modifier.fillMaxWidth(), ghost = true)
            } else {
                Text("¿Romper este sello?", style = Type.title.copy(fontSize = 19.sp), color = p.text, modifier = Modifier.padding(top = 16.dp))
                Text("El sello desaparece de tus Sellos. El libro no se toca.", style = Type.ui, color = p.text2, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(16.dp))
                Row {
                    PillButton("Mejor no", { breaking = false }, Modifier.weight(1f), ghost = true)
                    Spacer(Modifier.size(10.dp))
                    PillButton("Romper", { Stamps.unseal(book.id); onClose() }, Modifier.weight(1f), accent = true)
                }
            }
        }
    }
}
