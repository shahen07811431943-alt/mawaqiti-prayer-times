package com.mawaqiti.prayertimes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Cream = Color(0xFFF5EDD8)
private val CardWhite = Color(0xFFFFFFFF)
private val Brown = Color(0xFF3B2D1A)
private val BrownSoft = Brown.copy(alpha = .62f)
private val Gold = Color(0xFF8A6A2F)
private val Green = Color(0xFF4CAF50)
private val GreenDeep = Color(0xFF245B46)

private enum class Page(val label: String) {
    HOME("الرئيسية"), AZKAR("الأذكار"), QIBLA("القبلة"),
    MONTH("الجدول الشهري"), SETTINGS("الإعدادات"),
    COUNTDOWN("العد التنازلي"), LOCATION("الموقع"),
    PERMISSIONS("الأذونات"), ABOUT("حول التطبيق")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MawaqitiApp() }
    }
}

@Composable
private fun MawaqitiApp() {
    var page by remember { mutableStateOf(Page.HOME) }
    var city by remember { mutableStateOf("الموصل، العراق") }
    var dark by remember { mutableStateOf(false) }
    val bg = if (dark) Color(0xFF17251F) else Cream
    val surface = if (dark) Color(0xFF26382F) else CardWhite
    val text = if (dark) Color(0xFFF5EDD8) else Brown
    val muted = text.copy(alpha = .65f)

    MaterialTheme(
        colorScheme = if (dark) darkColorScheme(primary=Gold, background=bg, surface=surface, onSurface=text)
        else lightColorScheme(primary=GreenDeep, background=bg, surface=surface, onSurface=text)
    ) {
        Scaffold(
            containerColor = bg,
            bottomBar = {
                NavigationBar(containerColor = surface, contentColor = text) {
                    listOf(Page.HOME, Page.AZKAR, Page.QIBLA, Page.MONTH, Page.SETTINGS).forEach { p ->
                        NavigationBarItem(
                            selected = page == p,
                            onClick = { page = p },
                            icon = {
                                Icon(when (p) {
                                    Page.HOME -> Icons.Default.Home
                                    Page.AZKAR -> Icons.Default.MenuBook
                                    Page.QIBLA -> Icons.Default.Explore
                                    Page.MONTH -> Icons.Default.CalendarMonth
                                    else -> Icons.Default.Settings
                                }, contentDescription = p.label)
                            },
                            label = { Text(p.label, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Gold, selectedTextColor = Gold,
                                indicatorColor = Gold.copy(alpha = .14f),
                                unselectedIconColor = muted, unselectedTextColor = muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (page != Page.HOME) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal=18.dp, vertical=10.dp),
                        verticalAlignment=Alignment.CenterVertically
                    ) {
                        IconButton(onClick={page=Page.HOME}) { Icon(Icons.Default.ArrowBack, "رجوع", tint=text) }
                        Text(page.label, color=text, fontSize=20.sp, fontWeight=FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("مواقيتي", color=Gold, fontWeight=FontWeight.Bold)
                    }
                }
                when (page) {
                    Page.HOME -> HomeScreen(city, text, muted, surface,
                        onCity={page=Page.LOCATION}, onCountdown={page=Page.COUNTDOWN},
                        onOpen={page=it})
                    Page.AZKAR -> AzkarScreen(text, muted, surface)
                    Page.QIBLA -> QiblaScreen(text, muted)
                    Page.MONTH -> MonthlyScreen(text, muted, surface)
                    Page.SETTINGS -> SettingsScreen(text, muted, surface, dark,
                        onDark={dark=it}, onLocation={page=Page.LOCATION},
                        onPermissions={page=Page.PERMISSIONS}, onAbout={page=Page.ABOUT})
                    Page.COUNTDOWN -> CountdownScreen(text)
                    Page.LOCATION -> LocationScreen(city, text, muted, surface, onSelect={city=it;page=Page.HOME})
                    Page.PERMISSIONS -> PermissionsScreen(text, muted, surface)
                    Page.ABOUT -> InfoScreen("حول مواقيتي",
                        "تطبيق لمتابعة مواقيت الصلاة اليومية، والعدّ التنازلي للصلاة القادمة، والأذكار والأدعية، واتجاه القبلة، والجدول الشهري.", text)
                }
            }
        }
    }
}

@Composable
private fun Hero(title:String, subtitle:String, content:@Composable ColumnScope.()->Unit = {}) {
    Column(
        Modifier.fillMaxWidth()
            .background(Brush.linearGradient(listOf(GreenDeep, Color(0xFF183D32))), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Text(title, color=Color(0xFFE8D3A0), fontSize=14.sp, fontWeight=FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color=Color.White, fontSize=25.sp, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun HomeScreen(
    city:String, text:Color, muted:Color, surface:Color,
    onCity:()->Unit, onCountdown:()->Unit, onOpen:(Page)->Unit
) {
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding=PaddingValues(18.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("مواقيتي", color=GreenDeep, fontSize=27.sp, fontWeight=FontWeight.ExtraBold)
                    Text(city, color=muted, fontSize=13.sp)
                }
                IconButton(onClick=onCity) { Icon(Icons.Default.LocationOn, "تغيير الموقع", tint=Gold) }
                IconButton(onClick={onOpen(Page.SETTINGS)}) { Icon(Icons.Default.Notifications, "الإعدادات والتنبيهات", tint=Gold) }
            }
        }
        item {
            Hero("الصلاة القادمة", "الفجر") {
                Text("الوقت المتبقي للأذان", color=Color.White.copy(alpha=.8f))
                Text("--:--:--", color=Color(0xFFE8D3A0), fontSize=36.sp, fontWeight=FontWeight.ExtraBold)
                Text("سيظهر العدّ التنازلي بعد ربط محرك حساب المواقيت", color=Color.White.copy(alpha=.7f), fontSize=11.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick=onCountdown, colors=ButtonDefaults.outlinedButtonColors(contentColor=Color.White)) {
                    Icon(Icons.Default.Timer, null); Spacer(Modifier.width(6.dp)); Text("عرض العدّ التنازلي")
                }
            }
        }
        item { Text("مواقيت الصلاة اليوم", color=text, fontSize=18.sp, fontWeight=FontWeight.Bold) }
        items(listOf("الفجر","الشروق","الظهر","العصر","المغرب","العشاء")) { prayer ->
            Row(
                Modifier.fillMaxWidth().background(surface, RoundedCornerShape(16.dp)).padding(16.dp),
                verticalAlignment=Alignment.CenterVertically
            ) {
                Icon(Icons.Default.WbTwilight, null, tint=Gold)
                Text(prayer, Modifier.weight(1f).padding(horizontal=12.dp), color=text, fontWeight=FontWeight.SemiBold)
                Text("يُحسب حسب الموقع", color=muted, fontSize=12.sp)
            }
        }
        item {
            Text("الوصول السريع", color=text, fontSize=18.sp, fontWeight=FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                QuickAction("الأذكار", Icons.Default.MenuBook, Modifier.weight(1f)) { onOpen(Page.AZKAR) }
                QuickAction("القبلة", Icons.Default.Explore, Modifier.weight(1f)) { onOpen(Page.QIBLA) }
                QuickAction("الشهر", Icons.Default.CalendarMonth, Modifier.weight(1f)) { onOpen(Page.MONTH) }
            }
        }
    }
}

@Composable
private fun QuickAction(label:String, icon:androidx.compose.ui.graphics.vector.ImageVector, modifier:Modifier=Modifier, onClick:()->Unit) {
    Column(
        modifier.background(Color(0xFFE9DFC9), RoundedCornerShape(16.dp))
            .clickable(onClick=onClick).padding(vertical=14.dp, horizontal=5.dp),
        horizontalAlignment=Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint=GreenDeep)
        Spacer(Modifier.height(5.dp))
        Text(label, color=Brown, fontSize=11.sp, fontWeight=FontWeight.SemiBold)
    }
}

@Composable
private fun CountdownScreen(text:Color) {
    Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment=Alignment.Center) {
        Hero("الصلاة القادمة", "الفجر") {
            Text("الوقت المتبقي", color=Color.White.copy(alpha=.8f))
            Text("--:--:--", color=Color(0xFFE8D3A0), fontSize=42.sp, fontWeight=FontWeight.ExtraBold)
            Text("العداد مرتبط ببيانات المواقيت عند تفعيل محرك الحساب.", color=Color.White.copy(alpha=.75f), textAlign=TextAlign.Center)
        }
    }
}

@Composable
private fun AzkarScreen(text:Color, muted:Color, surface:Color) {
    var category by remember { mutableStateOf("أذكار الصباح") }
    val categories = listOf("أذكار الصباح","أذكار المساء","أذكار الصلاة","أذكار النوم","أدعية قرآنية","أدعية نبوية","التسبيح")
    val samples = when(category) {
        "أذكار الصباح" -> listOf("أصبحنا وأصبح الملك لله","اللهم بك أصبحنا وبك أمسينا","سبحان الله وبحمده")
        "أذكار المساء" -> listOf("أمسينا وأمسى الملك لله","اللهم بك أمسينا وبك أصبحنا","أعوذ بكلمات الله التامات من شر ما خلق")
        "أذكار الصلاة" -> listOf("أستغفر الله","اللهم أنت السلام ومنك السلام","سبحان الله، والحمد لله، والله أكبر")
        "أذكار النوم" -> listOf("باسمك اللهم أموت وأحيا","آية الكرسي","سبحان الله 33، الحمد لله 33، الله أكبر 34")
        else -> listOf("ربنا آتنا في الدنيا حسنة وفي الآخرة حسنة وقنا عذاب النار","رب اشرح لي صدري ويسر لي أمري","اللهم اغفر لي وارحمني")
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("الأذكار والأدعية", color=text, fontSize=21.sp, fontWeight=FontWeight.Bold) }
        item {
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                items(categories) { item ->
                    FilterChip(selected=category==item, onClick={category=item}, label={Text(item)})
                }
            }
        }
        items(samples) { zekr ->
            var count by remember(zekr) { mutableIntStateOf(0) }
            Card(colors=CardDefaults.cardColors(containerColor=surface), shape=RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(zekr, color=text, fontSize=18.sp, textAlign=TextAlign.Center, lineHeight=30.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("التكرار: $count", color=muted)
                        Spacer(Modifier.width(14.dp))
                        Button(onClick={count++}, colors=ButtonDefaults.buttonColors(containerColor=Gold)) { Text("تسبيح", color=Color.White) }
                        TextButton(onClick={count=0}) { Text("إعادة") }
                    }
                }
            }
        }
    }
}

@Composable
private fun QiblaScreen(text:Color, muted:Color) {
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment=Alignment.CenterHorizontally,
        verticalArrangement=Arrangement.Center
    ) {
        Box(
            Modifier.size(250.dp).background(
                Brush.radialGradient(listOf(Color(0xFF547B61), Color(0xFF173D32))), CircleShape
            ), contentAlignment=Alignment.Center
        ) {
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(Icons.Default.Explore, null, tint=Color(0xFFE8D3A0), modifier=Modifier.size(112.dp))
                Text("الكعبة المشرفة", color=Color.White, fontWeight=FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(22.dp))
        Text("اتجاه القبلة", color=text, fontSize=23.sp, fontWeight=FontWeight.Bold)
        Text("تعرض هذه الشاشة بوصلة القبلة. يلزم ربط مستشعر الاتجاه وخدمة الموقع لعرض الزاوية الحقيقية.", color=muted, textAlign=TextAlign.Center)
    }
}

@Composable
private fun MonthlyScreen(text:Color, muted:Color, surface:Color) {
    var month by remember { mutableStateOf("هذا الشهر") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("جدول مواقيت الصلاة", color=text, fontSize=20.sp, fontWeight=FontWeight.Bold, modifier=Modifier.weight(1f))
            TextButton(onClick={month=if(month=="هذا الشهر") "الشهر القادم" else "هذا الشهر"}) { Text(month) }
        }
        Text("عرض شهري لأوقات الصلوات الخمس والشروق حسب المدينة المحددة.", color=muted, fontSize=12.sp)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().background(Gold.copy(alpha=.15f), RoundedCornerShape(12.dp)).padding(12.dp)) {
            listOf("اليوم","الفجر","الظهر","العصر","المغرب","العشاء").forEach {
                Text(it, Modifier.weight(1f), color=text, fontSize=10.sp, fontWeight=FontWeight.Bold, textAlign=TextAlign.Center)
            }
        }
        (1..30).forEach { day ->
            Row(Modifier.fillMaxWidth().padding(vertical=5.dp).background(surface, RoundedCornerShape(10.dp)).padding(11.dp)) {
                listOf("$day","—:—","—:—","—:—","—:—","—:—").forEach {
                    Text(it, Modifier.weight(1f), color=if(it=="$day") Gold else muted, fontSize=10.sp, textAlign=TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    text:Color, muted:Color, surface:Color, dark:Boolean,
    onDark:(Boolean)->Unit, onLocation:()->Unit, onPermissions:()->Unit, onAbout:()->Unit
) {
    var adhan by remember { mutableStateOf(true) }
    var vibration by remember { mutableStateOf(true) }
    var silent by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("إعدادات التطبيق", color=text, fontSize=21.sp, fontWeight=FontWeight.Bold) }
        item { SettingToggle("تشغيل تنبيه الأذان","تنبيه عند دخول وقت الصلاة",adhan,{adhan=it},text,surface) }
        item { SettingToggle("الاهتزاز","اهتزاز الجهاز مع التنبيه",vibration,{vibration=it},text,surface) }
        item { SettingToggle("الصامت التلقائي","تفعيل وضع الصامت وفق إعدادات الصلاة",silent,{silent=it},text,surface) }
        item { SettingToggle("الوضع الداكن","تغيير ألوان واجهة التطبيق",dark,onDark,text,surface) }
        item { SettingRow("إعداد الموقع","تحديد المدينة أو الموقع الجغرافي",Icons.Default.LocationOn,text,muted,surface,onLocation) }
        item { SettingRow("الأذونات","إشعارات ومنبهات وبطارية",Icons.Default.Security,text,muted,surface,onPermissions) }
        item { SettingRow("حول التطبيق","معلومات التطبيق",Icons.Default.Info,text,muted,surface,onAbout) }
        item { Text("إعدادات الصوت والموقع والسطوع التفصيلية تُربط بخدمات النظام في مرحلة تفعيل الوظائف.", color=muted, fontSize=12.sp) }
    }
}

@Composable
private fun SettingToggle(title:String, description:String, checked:Boolean, onChange:(Boolean)->Unit, text:Color, surface:Color) {
    Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(15.dp)).padding(15.dp), verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color=text, fontWeight=FontWeight.Bold)
            Text(description, color=text.copy(alpha=.62f), fontSize=12.sp)
        }
        Switch(checked=checked, onCheckedChange=onChange)
    }
}

@Composable
private fun SettingRow(title:String, description:String, icon:androidx.compose.ui.graphics.vector.ImageVector, text:Color, muted:Color, surface:Color, onClick:()->Unit) {
    Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(15.dp)).clickable(onClick=onClick).padding(15.dp), verticalAlignment=Alignment.CenterVertically) {
        Icon(icon, null, tint=Gold)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color=text, fontWeight=FontWeight.Bold)
            Text(description, color=muted, fontSize=12.sp)
        }
        Icon(Icons.Default.ChevronLeft, null, tint=muted)
    }
}

@Composable
private fun LocationScreen(city:String, text:Color, muted:Color, surface:Color, onSelect:(String)->Unit) {
    val cities = listOf("الموصل، العراق","بغداد، العراق","البصرة، العراق","أربيل، العراق","النجف، العراق","كربلاء، العراق")
    var search by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("إعداد الموقع الجغرافي", color=text, fontSize=20.sp, fontWeight=FontWeight.Bold)
        Text("الموقع الحالي: $city", color=muted, fontSize=13.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value=search, onValueChange={search=it}, modifier=Modifier.fillMaxWidth(), label={Text("ابحث عن مدينة")}, leadingIcon={Icon(Icons.Default.Search,null)})
        Spacer(Modifier.height(8.dp))
        cities.filter{it.contains(search, ignoreCase=true)}.forEach { item ->
            Row(Modifier.fillMaxWidth().padding(vertical=4.dp).background(surface, RoundedCornerShape(12.dp)).clickable{onSelect(item)}.padding(15.dp), verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint=Gold)
                Spacer(Modifier.width(10.dp))
                Text(item, color=text, modifier=Modifier.weight(1f))
                if(item==city) Icon(Icons.Default.CheckCircle, null, tint=Green)
            }
        }
        Text("اختيار المدينة هنا يحدّث المدينة المعروضة في الواجهة. تحديد GPS التلقائي يحتاج ربط صلاحيات الموقع.", color=muted, fontSize=12.sp)
    }
}

@Composable
private fun PermissionsScreen(text:Color, muted:Color, surface:Color) {
    val permissions = listOf(
        "إرسال الإشعارات" to "إظهار تنبيه وقت الصلاة على الشاشة",
        "المنبهات الدقيقة" to "المساعدة على تشغيل التنبيه في وقته",
        "السماح بالعمل في الخلفية" to "تقليل احتمال إيقاف الأذان بواسطة إدارة البطارية",
        "عرض شاشة الأذان" to "إظهار شاشة التنبيه فوق التطبيقات"
    )
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        item { Text("الأذونات المطلوبة", color=text, fontSize=20.sp, fontWeight=FontWeight.Bold) }
        item { Text("تساعد هذه الأذونات على تحسين موثوقية التنبيهات. يمكن مراجعتها من إعدادات أندرويد.", color=muted, fontSize=13.sp) }
        items(permissions) { (title,desc) ->
            Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(15.dp)).padding(15.dp), verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.Security, null, tint=Gold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(title, color=text, fontWeight=FontWeight.Bold); Text(desc, color=muted, fontSize=12.sp) }
                Text("إعداد", color=Gold, fontSize=12.sp)
            }
        }
    }
}

@Composable
private fun InfoScreen(title:String, body:String, text:Color) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Hero("مواقيتي", title) { Text(body, color=Color.White, lineHeight=26.sp) }
    }
}
