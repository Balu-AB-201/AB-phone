package com.balu.abglassdialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

data class Person(val name: String, val number: String)
data class Recent(val name: String, val number: String, val type: Int, val date: Long)

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissions.launch(arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG, Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE))
        handleDialIntent(intent)
        setContent {
            var dark by remember { mutableStateOf(true) }
            var tab by remember { mutableStateOf(0) }
            var number by remember { mutableStateOf(intent?.data?.schemeSpecificPart.orEmpty()) }
            var query by remember { mutableStateOf("") }
            val contacts = remember { mutableStateListOf<Person>() }
            val recents = remember { mutableStateListOf<Recent>() }
            LaunchedEffect(Unit) {
                contacts.clear(); contacts.addAll(loadContacts())
                recents.clear(); recents.addAll(loadRecents())
            }
            GlassTheme(dark) {
                Box(Modifier.fillMaxSize().background(
                    Brush.linearGradient(if (dark) listOf(Color(0xFF07111F), Color(0xFF172A43), Color(0xFF090E19))
                    else listOf(Color(0xFFEAF3FF), Color(0xFFD8E7F7), Color(0xFFF7FAFF)))
                )) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                        Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("AB PHONE", color = if (dark) Color.White else Color(0xFF15243A), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                                Text(listOf("Dialer", "Contacts", "Recents")[tab], color = if (dark) Color.White else Color(0xFF15243A), fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                            }
                            GlassButton(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode) { dark = !dark }
                            Spacer(Modifier.width(8.dp))
                            GlassButton(Icons.Default.Settings) { requestDefaultDialer() }
                        }
                        when (tab) {
                            0 -> DialPad(number, { number = it }, { placeCall(number) }, { number = number.dropLast(1) })
                            1 -> {
                                SearchField(query, { query = it }, dark)
                                LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp)) {
                                    items(contacts.filter { it.name.contains(query, true) || it.number.contains(query) }) { person ->
                                        PersonRow(person.name, person.number, dark) { number = person.number; tab = 0 }
                                    }
                                }
                            }
                            else -> LazyColumn(contentPadding = PaddingValues(bottom = 100.dp)) {
                                items(recents) { item -> PersonRow(item.name, item.number, dark) { number = item.number; tab = 0 } }
                            }
                        }
                    }
                    Row(
                        Modifier.align(Alignment.BottomCenter).padding(start = 18.dp, end = 18.dp, bottom = 20.dp)
                            .fillMaxWidth().clip(RoundedCornerShape(30.dp))
                            .background(if (dark) Color.White.copy(.12f) else Color.White.copy(.65f))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(Icons.Default.Dialpad, Icons.Default.People, Icons.Default.History).forEachIndexed { i, icon ->
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable { tab = i }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(icon, null, tint = if (tab == i) Color(0xFF70C9FF) else if (dark) Color.White.copy(.65f) else Color(0xFF50627A))
                                Text(listOf("Keypad", "Contacts", "Recents")[i], fontSize = 11.sp, color = if (dark) Color.White else Color(0xFF26364A))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDialIntent(intent)
    }

    private fun handleDialIntent(i: Intent?) {
        if (i?.action == Intent.ACTION_DIAL || i?.action == Intent.ACTION_VIEW) {
            // The dial string is initialized from the incoming tel: intent.
        }
    }

    private fun requestDefaultDialer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(RoleManager::class.java)
            if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER))
                startActivity(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        } else {
            val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            startActivity(Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName))
        }
    }

    private fun placeCall(value: String) {
        if (value.isBlank()) return
        val uri = Uri.fromParts("tel", value, null)
        val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        runCatching { tm.placeCall(uri, Bundle()) }.onFailure {
            startActivity(Intent(Intent.ACTION_DIAL, uri))
        }
    }

    private fun loadContacts(): List<Person> {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val out = mutableListOf<Person>()
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
            null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use { c ->
            while (c.moveToNext()) out.add(Person(c.getString(0) ?: "Unknown", c.getString(1) ?: ""))
        }
        return out.distinctBy { it.number }
    }

    private fun loadRecents(): List<Recent> {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return emptyList()
        val out = mutableListOf<Recent>()
        contentResolver.query(CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE),
            null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
            while (c.moveToNext()) out.add(Recent(c.getString(0) ?: c.getString(1), c.getString(1) ?: "", c.getInt(2), c.getLong(3)))
        }
        return out
    }
}

@Composable
fun GlassTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFF80D4FF), surface = Color(0xFF15243A))
        else lightColorScheme(primary = Color(0xFF1678B8), surface = Color(0xFFF4F8FF)), content = content)
}

@Composable
fun GlassSurface(modifier: Modifier = Modifier, dark: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(28.dp))
        .background(Brush.linearGradient(if (dark) listOf(Color.White.copy(.17f), Color.White.copy(.055f))
        else listOf(Color.White.copy(.78f), Color.White.copy(.35f))))
        .padding(14.dp), content = content)
}

@Composable
fun GlassButton(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(.14f)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White)
    }
}

@Composable
fun DialPad(number: String, onNumber: (String) -> Unit, onCall: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        GlassSurface(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(54.dp), contentAlignment = Alignment.Center) {
                Text(if (number.isEmpty()) "Enter number" else number, color = Color.White, fontSize = 25.sp, maxLines = 1)
            }
        }
        Spacer(Modifier.height(20.dp))
        val keys = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { (digit, letters) ->
                    Column(Modifier.padding(vertical = 5.dp).size(82.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color.White.copy(.22f), Color.White.copy(.07f))))
                        .clickable { onNumber(number + digit) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(digit, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
                        Text(letters, color = Color.White.copy(.65f), fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            Spacer(Modifier.size(58.dp))
            Box(Modifier.size(66.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFF45D69A), Color(0xFF159B75))))
                .clickable { onCall() }, contentAlignment = Alignment.Center) { Icon(Icons.Default.Call, null, tint = Color.White, modifier = Modifier.size(30.dp)) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Backspace, null, tint = Color.White) }
        }
        Spacer(Modifier.height(12.dp))
        Text("Hold 0 for +", color = Color.White.copy(.55f), fontSize = 12.sp)
    }
}

@Composable
fun PersonRow(name: String, number: String, dark: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(20.dp))
        .background(if (dark) Color.White.copy(.10f) else Color.White.copy(.65f))
        .clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF6CBCEB).copy(.25f)), contentAlignment = Alignment.Center) {
            Text(name.take(1).uppercase(), color = if (dark) Color.White else Color(0xFF1B3550), fontWeight = FontWeight.Bold)
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(name, color = if (dark) Color.White else Color(0xFF182A40), fontWeight = FontWeight.SemiBold)
            Text(number, color = if (dark) Color.White.copy(.65f) else Color(0xFF52657B), fontSize = 13.sp)
        }
        Icon(Icons.Default.Call, null, tint = Color(0xFF48C995))
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, dark: Boolean) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(if (dark) .13f else .65f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, tint = if (dark) Color.White else Color.DarkGray)
        Spacer(Modifier.width(8.dp))
        BasicTextField(value, onChange, modifier = Modifier.fillMaxWidth(), singleLine = true,
            decorationBox = { inner ->
                if (value.isEmpty()) Text("Search contacts", color = if (dark) Color.White.copy(.6f) else Color.Gray)
                inner()
            })
    }
}

@Composable
fun CallActivityContent(onAnswer: () -> Unit, onEnd: () -> Unit) { }
