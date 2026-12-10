package com.mawaqiti.prayertimes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.RowScope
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

private val Emerald = Color(0xFF075548)
private val Deep = Color(0xFF062B32)
private val Gold = Color(0xFFD7B66B)
private val Cream = Color(0xFFF7F4EC)
private val Night = Color(0xFF091B2B)

private enum class Page(val label: String) {
    HOME("الرئيسية"), COUNTDOWN("العد التنازلي"), CALENDAR("التقويم الشهري"),
    ALERTS("التنبيهات"), QIBLA("اتجاه القبلة"), MOSQUES("المساجد القريبة"),
    MOSQUE_DETAIL("تفاصيل المسجد"), DIRECTIONS("الوصول إلى المسجد"),
    CITY("اختيار المدينة"), CALC("طريقة حساب المواقيت"), LOCATION("إعداد الموقع"),
    DATE("إعدادات التاريخ"), LIGHT("المظهر الفاتح"), DARK("المظهر الداكن"),
    MENU("القائمة"), ABOUT("حول التطبيق"), HELP("المساعدة"), WELCOME("الترحيب")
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
    var dark by remember { mutableStateOf(false) }
    val bg = if (dark) Night else Cream
    val surface = if (dark) Color(0xFF142B3B) else Color.White
    val text = if (dark) Color(0xFFF6F2E8) else Color(0xFF172B29)
    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary=Gold, background=bg, surface=surface) else lightColorScheme(primary=Emerald, background=bg, surface=surface)) {
        Scaffold(containerColor=bg, bottomBar={
            NavigationBar(containerColor=surface) {
                listOf(Page.HOME, Page.MOSQUES, Page.QIBLA, Page.MENU).forEach { p ->
                    NavigationBarItem(selected=page==p, onClick={page=p}, icon={
                        Icon(when(p){Page.HOME->Icons.Default.Home;Page.MOSQUES->Icons.Default.AccountBalance;Page.QIBLA->Icons.Default.Explore;else->Icons.Default.Menu}, null)
                    }, label={Text(p.label, fontSize=10.sp)})
                }
            }
        }) { pad ->
            Column(Modifier.fillMaxSize().padding(pad)) {
                if (page != Page.HOME && page != Page.MENU) {
                    Row(Modifier.fillMaxWidth().padding(horizontal=18.dp, vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
                        IconButton(onClick={page=Page.HOME}) { Icon(Icons.Default.ArrowBack, "رجوع", tint=text) }
                        Text(page.label, color=text, fontSize=20.sp, fontWeight=FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.Mosque, null, tint=Gold)
                    }
                }
                when(page) {
                    Page.HOME -> HomeScreen(text, surface, onOpen={page=it})
                    Page.COUNTDOWN -> CountdownScreen()
                    Page.CALENDAR -> CalendarScreen(text, surface)
                    Page.ALERTS -> AlertsScreen(text, surface)
                    Page.QIBLA -> QiblaScreen(text)
                    Page.MOSQUES -> MosquesScreen(text, surface, onOpen={page=Page.MOSQUE_DETAIL})
                    Page.MOSQUE_DETAIL -> MosqueDetailScreen(text, onDirections={page=Page.DIRECTIONS})
                    Page.DIRECTIONS -> SimpleInfoScreen("الاتجاهات إلى المسجد", "ستظهر هنا خريطة الطريق والمسافة بعد تفعيل خدمة الموقع.", text)
                    Page.CITY -> CityScreen(text)
                    Page.CALC -> ChoiceScreen(listOf("أم القرى","رابطة العالم الإسلامي","الهيئة المصرية العامة للمساحة","جامعة العلوم الإسلامية بكراتشي","طريقة مخصصة"), text)
                    Page.LOCATION -> SimpleInfoScreen("إعداد الموقع", "اختر تحديد الموقع تلقائياً أو أدخل مدينتك يدوياً. يتطلب التحديد التلقائي إذن الموقع.", text)
                    Page.DATE -> ChoiceScreen(listOf("هجري وميلادي","هجري","ميلادي"), text)
                    Page.LIGHT -> ThemeScreen("الوضع الفاتح", text, onSelect={dark=false})
                    Page.DARK -> ThemeScreen("الوضع الداكن", text, onSelect={dark=true})
                    Page.MENU -> MenuScreen(text, onOpen={page=it})
                    Page.ABOUT -> SimpleInfoScreen("مواقيتي", "الإصدار 1.0.0\nتطبيق لمتابعة مواقيت الصلاة والقبلة والمساجد القريبة.\n\nسياسة الخصوصية • شروط الاستخدام", text)
                    Page.HELP -> SimpleInfoScreen("المساعدة والدعم", "يمكنك من هنا الوصول إلى الأسئلة الشائعة وإرسال ملاحظاتك حول التطبيق.", text)
                    Page.WELCOME -> SimpleInfoScreen("مرحباً بك في مواقيتي", "مواقيت الصلاة أينما كنت، بتصميم أنيق وتجربة سهلة.", text)
                }
            }
        }
    }
}

@Composable
private fun Hero(title:String, subtitle:String, content:@Composable ColumnScope.()->Unit={}) {
    Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Emerald, Deep)), RoundedCornerShape(28.dp)).padding(20.dp)) {
        Text(title, color=Gold, fontSize=15.sp, fontWeight=FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color=Color.White, fontSize=25.sp, fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        content()
    }
}
@Composable
private fun HomeScreen(text:Color, surface:Color, onOpen:(Page)->Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding=PaddingValues(18.dp), verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("مواقيتي", color=Emerald, fontSize=27.sp, fontWeight=FontWeight.ExtraBold)
                    Text("بغداد، العراق", color=text, fontSize=12.sp)
                }
                IconButton(onClick={onOpen(Page.ALERTS)}) { Icon(Icons.Default.Notifications, "التنبيهات", tint=Gold) }
                IconButton(onClick={onOpen(Page.CITY)}) { Icon(Icons.Default.LocationOn, "المدينة", tint=Emerald) }
            }
        }
        item {
            Hero(title="الصلاة القادمة", subtitle="الفجر") {
                Text("متبقي على الأذان", color=Color.White.copy(alpha=.8f))
                Text("02:18:27", color=Gold, fontSize=34.sp, fontWeight=FontWeight.Bold)
                Text("وقت تجريبي إلى حين ربط محرك المواقيت", color=Color.White.copy(alpha=.65f), fontSize=10.sp)
            }
        }
        item { Text("مواقيت الصلاة اليوم", color=text, fontSize=18.sp, fontWeight=FontWeight.Bold) }
        items(listOf("الفجر" to "4:37 ص","الشروق" to "6:00 ص","الظهر" to "12:11 م","العصر" to "3:30 م","المغرب" to "6:53 م","العشاء" to "8:23 م")) { (name,time) ->
            Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Default.WbTwilight, null, tint=Gold)
                Text(name, Modifier.weight(1f).padding(horizontal=12.dp), color=text, fontWeight=FontWeight.SemiBold)
                Text(time, color=Emerald, fontWeight=FontWeight.Bold)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                QuickAction("العد التنازلي", Icons.Default.Timer){onOpen(Page.COUNTDOWN)}
                QuickAction("التقويم", Icons.Default.CalendarMonth){onOpen(Page.CALENDAR)}
                QuickAction("القبلة", Icons.Default.Explore){onOpen(Page.QIBLA)}
            }
        }
    }
}
@Composable
private fun RowScope.QuickAction(label:String, icon:androidx.compose.ui.graphics.vector.ImageVector, onClick:()->Unit) {
    Column(Modifier.weight(1f).background(Color(0xFFE8E0CD), RoundedCornerShape(16.dp)).clickable(onClick=onClick).padding(12.dp), horizontalAlignment=Alignment.CenterHorizontally) {
        Icon(icon, null, tint=Emerald); Text(label, color=Deep, fontSize=11.sp, textAlign=TextAlign.Center)
    }
}
@Composable
private fun CountdownScreen() {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Deep, Emerald))), contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally, modifier=Modifier.padding(24.dp)) {
            Icon(Icons.Default.DarkMode, null, tint=Gold, modifier=Modifier.size(58.dp))
            Text("الصلاة القادمة", color=Gold)
            Text("الفجر", color=Color.White, fontSize=32.sp, fontWeight=FontWeight.Bold)
            Text("02:18:27", color=Color.White, fontSize=44.sp, fontWeight=FontWeight.ExtraBold)
            Text("الوقت المعروض تجريبي إلى حين ربط محرك المواقيت", color=Color.White.copy(alpha=.7f), textAlign=TextAlign.Center)
        }
    }
}
@Composable
private fun CalendarScreen(text:Color, surface:Color) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("التقويم الهجري والميلادي", color=text, fontWeight=FontWeight.Bold, fontSize=18.sp)
        Spacer(Modifier.height(14.dp))
        Row { listOf("ح","ن","ث","ر","خ","ج","س").forEach { Text(it, Modifier.weight(1f), color=Emerald, textAlign=TextAlign.Center, fontWeight=FontWeight.Bold) } }
        for (r in 0..4) Row(Modifier.padding(vertical=8.dp)) { for(c in 0..6) {
            val n=r*7+c+1
            Box(Modifier.weight(1f).padding(3.dp).aspectRatio(1f).background(if(n==15) Emerald else surface, CircleShape), contentAlignment=Alignment.Center) {
                Text("$n", color=if(n==15) Color.White else text)
            }
        } }
        Text("مواقيت اليوم", color=text, fontWeight=FontWeight.Bold, fontSize=18.sp)
        Text("الفجر 4:37 ص     الظهر 12:11 م     العصر 3:30 م", color=text)
    }
}
@Composable
private fun AlertsScreen(text:Color, surface:Color) {
    var adhan by remember { mutableStateOf(true) }; var reminder by remember { mutableStateOf(true) }; var silent by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        SettingSwitch("تنبيه وقت الصلاة","إشعار عند دخول وقت الصلاة",adhan,{adhan=it},text,surface)
        SettingSwitch("تنبيه الأذان","تشغيل صوت الأذان",reminder,{reminder=it},text,surface)
        SettingSwitch("وضع عدم الإزعاج","كتم التنبيهات وفق جدول محدد",silent,{silent=it},text,surface)
        Text("صوت الأذان", color=text, fontWeight=FontWeight.Bold)
        Card { ListItem(headlineContent={Text("أذان المدينة المنورة")}, supportingContent={Text("معاينة الصوت لاحقاً")}, leadingContent={Icon(Icons.Default.PlayArrow,null)}) }
    }
}
@Composable
private fun SettingSwitch(title:String,desc:String,checked:Boolean,onChange:(Boolean)->Unit,text:Color,surface:Color) {
    Row(Modifier.fillMaxWidth().background(surface,RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title,color=text,fontWeight=FontWeight.Bold); Text(desc,color=text.copy(alpha=.65f),fontSize=12.sp) }
        Switch(checked=checked,onCheckedChange=onChange)
    }
}
@Composable
private fun QiblaScreen(text:Color) {
    Column(Modifier.fillMaxSize().padding(22.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
        Box(Modifier.size(260.dp).background(Brush.radialGradient(listOf(Color(0xFF1A5D53),Night)),CircleShape), contentAlignment=Alignment.Center) {
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Icon(Icons.Default.Explore,null,tint=Gold,modifier=Modifier.size(130.dp))
                Text("الكعبة المشرفة",color=Color.White,fontWeight=FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp)); Text("اتجاه القبلة",color=text,fontSize=22.sp,fontWeight=FontWeight.Bold)
        Text("يتطلب تحديد الاتجاه الفعلي تفعيل مستشعرات الجهاز والموقع.",color=text,textAlign=TextAlign.Center)
    }
}
@Composable
private fun MosquesScreen(text:Color,surface:Color,onOpen:()->Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Text("أماكن العبادة بالقرب منك",color=text,fontWeight=FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        listOf("جامع النور" to "0.8 كم","جامع الرحمن" to "1.2 كم","المسجد الكبير" to "1.5 كم").forEach { (name,dist) ->
            Card(Modifier.fillMaxWidth().padding(vertical=5.dp).clickable{onOpen()}, colors=CardDefaults.cardColors(containerColor=surface)) {
                ListItem(headlineContent={Text(name)}, supportingContent={Text("بغداد • $dist")}, leadingContent={Icon(Icons.Default.Mosque,null,tint=Emerald)}, trailingContent={Icon(Icons.Default.ChevronLeft,null)})
            }
        }
    }
}
@Composable
private fun MosqueDetailScreen(text:Color,onDirections:()->Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Hero(title="جامع النور",subtitle="بغداد • العراق") { Text("معلومات الموقع والمسافة ستُحدّث بعد ربط الخرائط.",color=Color.White) }
        Text("التقييم والمرافق وساعات العمل ستعرض عند توفر بيانات موثوقة.",color=text)
        Button(onClick=onDirections,modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.buttonColors(containerColor=Emerald)){Text("الاتجاهات")}
    }
}
@Composable
private fun CityScreen(text:Color) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        OutlinedTextField(query,{query=it},modifier=Modifier.fillMaxWidth(),label={Text("ابحث عن مدينة")},leadingIcon={Icon(Icons.Default.Search,null)})
        listOf("بغداد","الموصل","البصرة","أربيل","النجف","كربلاء").filter{it.contains(query)}.forEach { city ->
            ListItem(headlineContent={Text(city,color=text)}, leadingContent={Icon(Icons.Default.LocationOn,null,tint=Emerald)}, modifier=Modifier.clickable{query=city})
        }
        Text("قائمة أولية؛ سيتم ربط قاعدة المدن لاحقاً.",color=text.copy(alpha=.6f),fontSize=12.sp)
    }
}
@Composable
private fun ChoiceScreen(options:List<String>, text:Color) {
    var selected by remember { mutableStateOf(options.first()) }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        options.forEach { option ->
            Row(Modifier.fillMaxWidth().padding(vertical=5.dp).background(MaterialTheme.colorScheme.surface,RoundedCornerShape(14.dp)).clickable{selected=option}.padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
                Text(option,Modifier.weight(1f),color=text); RadioButton(selected==option,{selected=option})
            }
        }
        Text("الاختيار الحالي: $selected",color=Emerald)
    }
}
@Composable
private fun ThemeScreen(title:String,text:Color,onSelect:()->Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Text(title,color=text,fontSize=22.sp,fontWeight=FontWeight.Bold)
        Card { ListItem(headlineContent={Text("معاينة مواقيتي")},supportingContent={Text("ألوان الواجهة حسب المظهر المحدد")}) }
        Button(onClick=onSelect,modifier=Modifier.fillMaxWidth()){Text("تفعيل هذا المظهر")}
    }
}
@Composable
private fun MenuScreen(text:Color,onOpen:(Page)->Unit) {
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(18.dp)) {
        item { Hero(title="أهلاً بك",subtitle="مواقيتي") { Text("رفيقك لمتابعة الصلاة والقبلة",color=Color.White) } }
        items(listOf(Page.CALENDAR,Page.ALERTS,Page.CITY,Page.CALC,Page.LOCATION,Page.DATE,Page.LIGHT,Page.DARK,Page.ABOUT,Page.HELP)) { p ->
            ListItem(headlineContent={Text(p.label,color=text)},leadingContent={Icon(Icons.Default.ChevronLeft,null,tint=Emerald)},modifier=Modifier.clickable{onOpen(p)})
        }
    }
}
@Composable
private fun SimpleInfoScreen(title:String,body:String,text:Color) {
    Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
        Hero(title="مواقيتي",subtitle=title){Text(body,color=Color.White,lineHeight=25.sp)}
    }
}
