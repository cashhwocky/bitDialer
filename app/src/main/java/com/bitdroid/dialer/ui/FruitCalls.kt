package com.bitdroid.dialer.ui

import dev.chrisbanes.haze.hazeSource
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.IconButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitdroid.dialer.data.CallEntry
import com.bitdroid.dialer.data.CallKind
import com.bitdroid.dialer.data.Contact
import com.bitdroid.dialer.data.Phone

/** Fruit calls screen: big title, favorites, recents with an All/Missed toggle, and a floating glass tab bar. */
@Composable
fun FruitCallsScreen(vm: DialerViewModel) {
    val recents by vm.recents.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val missed by vm.missed.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    var onlyMissed by remember { mutableStateOf(false) }
    val contactsTab = Bit.nothing && vm.nothingContacts
    val allContacts by androidx.compose.runtime.produceState(emptyList<com.bitdroid.dialer.data.Contacts.PhoneEntry>(), contactsTab) {
        if (contactsTab) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.bitdroid.dialer.data.Contacts.search(context, "", 2000)
        }
    }
    DisposableEffect(Unit) { onDispose { vm.markMissedSeen() } }
    val shown = if (onlyMissed) recents.filter { it.kind == CallKind.MISSED || it.kind == CallKind.REJECTED } else recents

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
            item(key = "head") {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 22.dp, end = 16.dp, top = 24.dp)) {
                    if (Bit.nothing) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { vm.push(Screen.SETTINGS) }) { Icon(Icons.Rounded.MoreVert, "Settings", tint = Bit.Text) }
                        }
                        NothingTitle(if (contactsTab) "Contacts" else "Phone")
                    } else Text("Calls", fontFamily = Body, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, letterSpacing = (-1.5).sp)
                    if (!contactsTab) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (missed > 0) (if (missed == 1) "1 missed call" else "$missed missed calls") else "No missed calls",
                        color = if (missed > 0) (if (Bit.nothing) Bit.Error else Bit.MissedPink) else Bit.TextDim, fontSize = 14.5.sp, fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.height(42.dp).clip(CircleShape).background(Bit.Surface).padding(4.dp)) {
                        listOf(false to "All", true to "Missed").forEach { (m, label) ->
                            val on = onlyMissed == m
                            Box(
                                Modifier.fillMaxHeight().clip(CircleShape).background(if (on) Bit.Accent else Color.Transparent)
                                    .squish { onlyMissed = m }.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (on) Bit.OnAccent else if (Bit.nothing) Bit.Text else Color(0xFFE8E0FF)) }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    }
                }
            }
            item(key = "fsi") { FullScreenCallsWarning() }
            if (query.isNotBlank()) {
                items(results, key = { "r" + it.name + it.number }) { r ->
                    FruitRow(Contact(r.number, r.name, r.photo, null), r.name, "${if (Bit.nothing) r.label else r.label.uppercase()} · ${Phone.format(context, r.number)}", null, false, onCall = { call(context, r.number) }, onLong = {})
                }
                if (results.isEmpty() && query.any(Char::isDigit)) {
                    item(key = "dial") { FruitRow(Contact(query, null, null, null), query, if (Bit.nothing) "Call this number" else "CALL THIS NUMBER", null, false, onCall = { call(context, query) }, onLong = {}) }
                }
            } else if (contactsTab) {
                items(allContacts, key = { it.name + it.number }) { r ->
                    Box(Modifier.padding(horizontal = 14.dp).padding(bottom = 2.dp).clip(RoundedCornerShape(18.dp)).background(Bit.Surface)) {
                        FruitRow(Contact(r.number, r.name, r.photo, null), r.name, r.label, null, false,
                            onCall = { call(context, r.number) }, onLong = {
                                val uri = android.provider.ContactsContract.Contacts.CONTENT_URI
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            })
                    }
                }
            } else {
                if (favorites.isNotEmpty() && !onlyMissed) {
                    item(key = "favs") {
                        if (Bit.nothing) Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Favorites", color = Bit.TextDim, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
                            favorites.take(6).chunked(3).forEach { group ->
                                Row(Modifier.fillMaxWidth()) {
                                    group.forEach { f -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        FruitFavorite(f, CircleShape, onCall = { call(context, f.number) }, onUnpin = vm::unpin)
                                    } }
                                    repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else Row(
                            Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 12.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(32.dp)).background(Bit.Surface.copy(alpha = 0.85f))
                                .padding(vertical = 14.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                        ) {
                            favorites.take(4).forEachIndexed { i, f -> FruitFavorite(f, favShapesFruit[i % favShapesFruit.size], onCall = { call(context, f.number) }, onUnpin = vm::unpin) }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            if (onlyMissed) "No missed calls." else "No calls yet. Tap Keypad to make one.",
                            color = Bit.TextDim, fontSize = 15.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 40.dp),
                        )
                    }
                } else {
                    itemsIndexed(shown, key = { _, e -> e.id }) { i, e ->
                        val miss = e.kind == CallKind.MISSED || e.kind == CallKind.REJECTED
                        Box(
                            Modifier.padding(horizontal = 16.dp).padding(bottom = if (Bit.nothing) 2.dp else 11.dp)
                                .clip(if (Bit.nothing) RoundedCornerShape(
                                    topStart = if (i == 0) 26.dp else 4.dp, topEnd = if (i == 0) 26.dp else 4.dp,
                                    bottomStart = if (i == shown.lastIndex) 26.dp else 4.dp, bottomEnd = if (i == shown.lastIndex) 26.dp else 4.dp
                                ) else RoundedCornerShape(28.dp)).background(if (miss) Bit.Pink else Bit.Surface),
                        ) { FruitRecent(e, vm) }
                    }
                }
            }
        }

    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.FruitTab(icon: ImageVector, label: String, on: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.weight(1f).squish(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(58.dp, 34.dp).clip(CircleShape).background(if (on) (if (Bit.hyper) Bit.Raised else Color.White.copy(alpha = 0.14f)) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = if (on) Bit.Text else Color(0xFFA0A0AA), modifier = Modifier.size(21.dp)) }
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (on) Bit.Text else Color(0xFFA0A0AA))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FruitFavorite(f: com.bitdroid.dialer.data.Favorite, shape: androidx.compose.ui.graphics.Shape, onCall: () -> Unit, onUnpin: (com.bitdroid.dialer.data.Favorite) -> Unit) {
    val view = LocalView.current
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onCall, onLongClick = { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); menu = true })
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Avatar(listOf(f.contact), if (Bit.nothing) 86.dp else 70.dp, shape = shape)
            if (f.missed > 0) Box(Modifier.align(Alignment.TopEnd).size(20.dp).clip(Shapes.Sunny).background(if (Bit.nothing) Bit.Error else Color(0xFFF28FB5)))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            f.contact.name?.substringBefore(' ') ?: f.number, fontSize = 12.5.sp, color = Bit.TextDim,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 80.dp),
        )
        FavoriteMenu(f, menu, { menu = false }, onUnpin)
    }
}

private val favShapesFruit = listOf(Shapes.Ripple, Shapes.Clover, Shapes.Circle, Shapes.Ripple7)

@Composable
private fun FruitRecent(e: CallEntry, vm: DialerViewModel) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val missed = e.kind == CallKind.MISSED || e.kind == CallKind.REJECTED
    val title = e.contact.name ?: Phone.format(context, e.number).ifBlank { "Unknown" }
    val sub = buildString {
        append(
            when (e.kind) {
                CallKind.OUTGOING -> "OUTGOING"
                CallKind.MISSED -> "MISSED"
                CallKind.REJECTED -> "DECLINED"
                CallKind.BLOCKED -> "BLOCKED"
                CallKind.VOICEMAIL -> "VOICEMAIL"
                CallKind.INCOMING -> "INCOMING"
            },
        )
        if (e.count > 1) append(" · ${e.count}×")
        if (!missed && e.durationSec > 0) append(" · ${duration(e.durationSec)}")
    }
    Box {
        FruitRow(e.contact, title, sub, if (Bit.nothing) shortTime(context, e.date) else shortTime(context, e.date).uppercase(), missed, onCall = { call(context, e.number) }, onLong = { menu = true })
        DropdownMenu(menu, { menu = false }, containerColor = Bit.SurfaceHigh) {
            DropdownMenuItem(text = { Text("Send message") }, onClick = {
                menu = false
                context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", e.number, null)))
            })
            e.contact.lookupUri?.let { uri ->
                DropdownMenuItem(text = { Text("Contact card") }, onClick = { menu = false; context.startActivity(Intent(Intent.ACTION_VIEW, uri)) })
            }
            DropdownMenuItem(text = { Text("Delete from history", color = Bit.Error) }, onClick = { menu = false; vm.deleteFromHistory(e.number) })
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FruitRow(contact: Contact, title: String, sub: String, time: String?, missed: Boolean, onCall: () -> Unit, onLong: () -> Unit) {
    val view = LocalView.current
    Row(
        Modifier.fillMaxWidth().combinedClickable(onClick = onCall, onLongClick = { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS); onLong() })
            .padding(start = 18.dp).height(70.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(listOf(contact), 48.dp, shape = if (missed) Shapes.Ripple7 else Shapes.Circle)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(Modifier.weight(1f).padding(end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, color = if (missed) (if (Bit.hyper || Bit.nothing) Bit.Error else Bit.MissedPink) else Bit.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sub, style = mono(11f, FontWeight.Medium, if (missed) Bit.MissedPink else Bit.TextDim, 0.3f), maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                }
                if (time != null) {
                    Text(time, style = mono(11f, FontWeight.Medium, Bit.TextDim, 0.3f), modifier = Modifier.padding(horizontal = 10.dp))
                }
                Box(Modifier.size(40.dp).squish(onClick = onCall).clip(Shapes.Clover).background(if (missed && Bit.nothing) Bit.SurfaceHigh else if (missed) Bit.PinkText else Bit.Accent), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Call, "Call", tint = if (missed && Bit.nothing) Bit.Error else Bit.OnAccent, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}
