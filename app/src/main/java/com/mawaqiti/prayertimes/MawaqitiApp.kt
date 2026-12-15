package com.mawaqiti.prayertimes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mawaqiti.prayertimes.engine.GeoPoint
import com.mawaqiti.prayertimes.engine.PrayerCalculationRepository
import com.mawaqiti.prayertimes.engine.PrayerDayResult
import com.mawaqiti.prayertimes.engine.PrayerEngine
import com.mawaqiti.prayertimes.engine.SeasonalTwilightCalibrator
import com.mawaqiti.prayertimes.engine.YearCalibrationReport
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class MawaqitiTab { TODAY, MONTH, VALIDATION }

@Composable
fun MawaqitiApp(point: GeoPoint?, onRequestLocation: () -> Unit) {
    var tab by remember { mutableStateOf(MawaqitiTab.TODAY) }
    val zoneId = TimeZone.getDefault().id
    val zone = remember(zoneId) { TimeZone.getTimeZone(zoneId) }
    val now = Calendar.getInstance(zone)
    val year = now.get(Calendar.YEAR)
    val month = now.get(Calendar.MONTH) + 1
    val day = now.get(Calendar.DAY_OF_MONTH)
    val twilightProfile = remember(year) { SeasonalTwilightCalibrator.fromReferenceTable(year, trainingDayParity = 0) }
    val prayerEngine = remember(twilightProfile) {
        PrayerEngine(seasonalTwilightProfile = twilightProfile)
    }
    val repository = remember(zoneId, prayerEngine) {
        PrayerCalculationRepository(engine = prayerEngine, zone = zone)
    }
    val seasonalCalibrationApplied = point?.let { twilightProfile.anglesFor(month, it) != null } ?: false

    var todayResult by remember { mutableStateOf<PrayerDayResult?>(null) }
    var monthResults by remember { mutableStateOf<List<PrayerDayResult>>(emptyList()) }
    var annualReport by remember { mutableStateOf<YearCalibrationReport?>(null) }
    var loadingToday by remember { mutableStateOf(false) }
    var loadingMonth by remember { mutableStateOf(false) }
    var loadingAnnual by remember { mutableStateOf(false) }
    var annualRequestId by remember { mutableIntStateOf(0) }

    LaunchedEffect(point, year, month, day, zoneId) {
        todayResult = null
        if (point != null) {
            loadingToday = true
            todayResult = withContext(Dispatchers.Default) {
                repository.calculateDay(year, month, day, point)
            }
            loadingToday = false
        }
    }

    LaunchedEffect(point, year, month, zoneId, tab) {
        if (tab == MawaqitiTab.MONTH && point != null) {
            loadingMonth = true
            monthResults = withContext(Dispatchers.Default) {
                repository.calculateMonth(year, month, point)
            }
            loadingMonth = false
        }
    }

    LaunchedEffect(point, year, zoneId, annualRequestId) {
        if (annualRequestId > 0 && point != null) {
            loadingAnnual = true
            annualReport = withContext(Dispatchers.Default) {
                repository.compareYearToReference(year, point)
            }
            loadingAnnual = false
        }
    }

    Scaffold(bottomBar = {
        NavigationBar {
            NavigationBarItem(
                selected = tab == MawaqitiTab.TODAY,
                onClick = { tab = MawaqitiTab.TODAY },
                icon = { Text("☀") },
                label = { Text("اليوم") }
            )
            NavigationBarItem(
                selected = tab == MawaqitiTab.MONTH,
                onClick = { tab = MawaqitiTab.MONTH },
                icon = { Text("▦") },
                label = { Text("الشهر") }
            )
            NavigationBarItem(
                selected = tab == MawaqitiTab.VALIDATION,
                onClick = { tab = MawaqitiTab.VALIDATION },
                icon = { Text("✓") },
                label = { Text("المعايرة") }
            )
        }
    }) { padding ->
        val contentModifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 12.dp)
        Column(if (tab == MawaqitiTab.MONTH) contentModifier else contentModifier.verticalScroll(rememberScrollState())) {
            when (tab) {
                MawaqitiTab.TODAY -> TodayScreen(
                    year, month, day, point, todayResult, loadingToday,
                    repository, seasonalCalibrationApplied,
                    onRequestLocation
                )
                MawaqitiTab.MONTH -> MonthScreen(
                    year, month, point, monthResults, loadingMonth,
                    repository, onRequestLocation
                )
                MawaqitiTab.VALIDATION -> ValidationScreen(
                    year, point, repository, annualReport, loadingAnnual, annualRequestId > 0,
                    onRun = { annualRequestId++ },
                    onRequestLocation = onRequestLocation
                )
            }
        }
    }
}

@Composable
private fun TodayScreen(
    year: Int, month: Int, day: Int, point: GeoPoint?,
    result: PrayerDayResult?, loading: Boolean,
    repository: PrayerCalculationRepository, seasonalCalibrationApplied: Boolean,
    onRequestLocation: () -> Unit
) {
    Text("مواقيتي", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Ui.dark)
    Text("%02d/%02d/%04d".format(day, month, year), color = Ui.sub)
    LocationCard(point, onRequestLocation)
    Spacer(Modifier.height(12.dp))
    if (point == null) {
        Text("يلزم تحديد الموقع لحساب أوقات الصلاة حسب مكانك. لا تُعرض أوقات تخمينية.", color = Ui.dark)
    } else if (loading) {
        CircularProgressIndicator()
    } else if (result != null) {
        Text("أوقات اليوم المحسوبة", fontWeight = FontWeight.Bold, color = Ui.gold)
        Text(
            if (seasonalCalibrationApplied) "معايرة الفجر والعشاء الموسمية المحلية مفعّلة" else "زوايا الفجر والعشاء الافتراضية؛ لا توجد معايرة محلية لهذا الموقع",
            fontSize = 11.sp, color = Ui.sub
        )
        PrayerRow("الفجر", repository.format(result.calculated.fajr))
        PrayerRow("الشروق", repository.format(result.calculated.sunrise))
        PrayerRow("الظهر", repository.format(result.calculated.dhuhr))
        PrayerRow("العصر", repository.format(result.calculated.asr))
        PrayerRow("المغرب", repository.format(result.calculated.maghrib))
        PrayerRow("العشاء", repository.format(result.calculated.isha))
        Spacer(Modifier.height(10.dp))
        Text("مرجع الجدول المحفوظ", fontWeight = FontWeight.Bold, color = Ui.gold)
        Text("الجدول مرجع للمقارنة وليس بديلاً عن الحساب لموقعك الحالي.", fontSize = 12.sp, color = Ui.sub)
        val labels = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
        labels.forEachIndexed { index, label ->
            PrayerRow(label, repository.formatReferenceTime(year, month, day, result.reference.getOrNull(index), index))
        }
    }
    Spacer(Modifier.height(8.dp))
    Text("المنطقة الزمنية: ${TimeZone.getDefault().id}", fontSize = 11.sp, color = Ui.sub)
    Text("تُستخدم ساعة المنطقة الزمنية المضبوطة في الجهاز.", fontSize = 11.sp, color = Ui.sub)
}

@Composable
private fun LocationCard(point: GeoPoint?, onRequestLocation: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        colors = CardDefaults.cardColors(containerColor = Ui.gold.copy(alpha = 0.10f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("الموقع الجغرافي", fontWeight = FontWeight.Bold, color = Ui.dark)
            if (point == null) {
                Text("لم يُحدد الموقع بعد", color = Ui.sub, fontSize = 13.sp)
            } else {
                Text(
                    "خط العرض: %.6f   خط الطول: %.6f".format(point.latitude, point.longitude),
                    color = Ui.dark, fontSize = 12.sp
                )
                Text(if (point.elevationKnown) "ارتفاع GPS: %.0f متر".format(point.elevationMeters) else "ارتفاع GPS غير متاح؛ يلزم نموذج ارتفاعات DEM", color = Ui.sub, fontSize = 12.sp)
            }
            Button(onClick = onRequestLocation, modifier = Modifier.padding(top = 6.dp)) {
                Text(if (point == null) "تحديد موقعي عبر GPS" else "تحديث الموقع")
            }
        }
    }
}

@Composable
private fun MonthScreen(
    year: Int, month: Int, point: GeoPoint?, rows: List<PrayerDayResult>,
    loading: Boolean, repository: PrayerCalculationRepository,
    onRequestLocation: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("جدول الشهر", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ui.dark)
        Text("الشهر $month / $year", color = Ui.sub)
        if (point == null) {
            LocationCard(null, onRequestLocation)
        } else if (loading) {
            CircularProgressIndicator()
        } else if (rows.isEmpty()) {
            Text("لا توجد نتائج لهذا الشهر بعد.", color = Ui.sub)
        } else {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("يوم", "فجر", "شروق", "ظهر", "عصر", "مغرب", "عشاء").forEach {
                    Text(
                        it,
                        modifier = Modifier.weight(1f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ui.gold
                    )
                }
            }
            HorizontalDivider()
            LazyColumn(Modifier.weight(1f)) {
                items(rows) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("%02d".format(row.day), modifier = Modifier.weight(1f), fontSize = 10.sp, color = Ui.dark)
                        listOf(
                            row.calculated.fajr, row.calculated.sunrise, row.calculated.dhuhr,
                            row.calculated.asr, row.calculated.maghrib, row.calculated.isha
                        ).forEach { event ->
                            Text(repository.format(event), modifier = Modifier.weight(1f), fontSize = 9.sp, color = Ui.dark)
                        }
                    }
                    HorizontalDivider(color = Ui.dark.copy(alpha = 0.08f))
                }
            }
        }
    }
}

@Composable
private fun ValidationScreen(
    year: Int, point: GeoPoint?, repository: PrayerCalculationRepository, report: YearCalibrationReport?,
    loading: Boolean, requested: Boolean, onRun: () -> Unit,
    onRequestLocation: () -> Unit
) {
    Text("معايرة المحرك", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ui.dark)
    Text("اختبار سنوي مستقل عن أيام المعايرة", color = Ui.sub)
    Text("الأيام الزوجية لتقدير الزوايا الموسمية، والأيام الفردية للاختبار.", color = Ui.sub, fontSize = 11.sp)
    Text("الجدول المحفوظ لا يذكر سنة المصدر صراحة؛ تُعامل السنة المختارة كافتراض للمقارنة.", color = Ui.sub, fontSize = 11.sp)
    if (point == null) {
        LocationCard(null, onRequestLocation)
        return
    }
    if (!repository.isWithinReferenceArea(point)) {
        Text("المقارنة مع جدول مواقيتي متاحة فقط قرب موقع الجدول الأصلي (ضمن 2.5 كم). موقعك الحالي خارج هذه المنطقة.", color = Ui.sub)
        return
    }
    Button(onClick = onRun, modifier = Modifier.padding(vertical = 10.dp)) {
        Text("ابدأ مقارنة سنة $year")
    }
    if (loading) {
        CircularProgressIndicator()
        Text("تُحسب الأيام وتُقارن الأوقات الستة…", color = Ui.sub)
    } else if (requested && report != null) {
        Text("النتائج: ${report.year}", fontWeight = FontWeight.Bold, color = Ui.gold)
        Text("أيام المعايرة: ${report.trainingDayCount} (زوجية)")
        Text("أيام الاختبار المستقل: ${report.validationDayCount} (فردية)")
        Text("مقارنات التدريب: ${report.trainingComparedObservationCount} / ${report.trainingDayCount * 6}")
        Text("مقارنات الاختبار: ${report.comparedObservationCount} / ${report.validationDayCount * 6}")
        Text("إجمالي أوقات السنة: ${report.expectedObservationCount}")
        Text("أوقات حسابها غير متاح: ${report.missingCalculatedCount}")
        Text("قيم مرجعية غير صالحة: ${report.missingReferenceCount}")
        report.training?.let {
            Text("MAE التدريب (ليس مقياس الدقة النهائي): %.1f ثانية".format(it.meanAbsoluteErrorSeconds))
        }
        report.overall?.let {
            Text("MAE الاختبار المستقل: %.1f ثانية".format(it.meanAbsoluteErrorSeconds))
            Text("الانحياز الموقّع: %.1f ثانية".format(it.signedBiasSeconds))
            Text("الجذر التربيعي لمتوسط مربع الخطأ: %.1f ثانية".format(it.rootMeanSquareErrorSeconds))
            Text("المئين 95 للخطأ: %.1f ثانية".format(it.percentile95AbsoluteErrorSeconds))
            Text("أقصى خطأ: %.1f ثانية".format(it.maxAbsoluteErrorSeconds))
        }
        Spacer(Modifier.height(8.dp))
        Text("تفصيل حسب الصلاة", fontWeight = FontWeight.Bold, color = Ui.gold)
        report.byEvent.forEach { (event, stats) ->
            Text("$event — MAE %.1f ثانية، Bias %.1f ثانية".format(
                stats.meanAbsoluteErrorSeconds, stats.signedBiasSeconds
            ), fontSize = 12.sp)
        }
        Text(
            "هذه مقارنة مع جدول مرجعي محفوظ، وليست إثباتاً مستقلاً لصحة الرصد أو دقة العالم كله.",
            color = Ui.sub, fontSize = 11.sp
        )
    }
}

@Composable
private fun PrayerRow(name: String, time: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(name, fontSize = 17.sp, color = Ui.dark)
        Text(time, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ui.gold)
    }
    HorizontalDivider(color = Ui.dark.copy(alpha = 0.08f))
}
