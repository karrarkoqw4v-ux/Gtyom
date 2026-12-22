package com.alfarabi.app

import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/** مسار صفحة داخلية: نوعها + معامل اختياري (مثل غرفة المحادثة) */
data class Route(val k: String, val arg: String = "", val title: String = "")

class Nav {
    val stack = mutableStateListOf<Route>()
    var tab by mutableIntStateOf(0)
    fun go(r: Route) { stack.add(r) }
    /** الرجوع: يرجع للشاشة السابقة بالضبط */
    fun back(): Boolean { if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); return true }; if (tab != 0) { tab = 0; return true }; return false }
}

data class TabDef(val label: String, val icon: ImageVector, val key: String)

fun tabsFor(a: Account) = when (a.role) {
    "admin" -> listOf(TabDef("الرئيسية", Ic.home, "home"), TabDef("الإدارة", Ic.shield, "manage"), TabDef("المحادثات", Ic.chat, "chats"), TabDef("المدرسة", Ic.school, "school"), TabDef("المزيد", Ic.grid, "more"))
    "teacher" -> listOf(TabDef("الرئيسية", Ic.home, "home"), TabDef("الجدول", Ic.cal, "sched"), TabDef("المحادثات", Ic.chat, "chats"), TabDef("التحاضير", Ic.clip, "plans"), TabDef("المزيد", Ic.grid, "more"))
    else -> listOf(TabDef("الرئيسية", Ic.home, "home"), TabDef("الجدول", Ic.cal, "sched"), TabDef("المحادثات", Ic.chat, "chats"), TabDef("الدرجات", Ic.star, "grades"), TabDef("المزيد", Ic.grid, "more"))
}

@Composable
fun AppShell(a: Account, dark: Boolean, onDark: (Boolean) -> Unit, onLogout: () -> Unit) {
    val nav = remember { Nav() }
    val ver = rememberDataVersion()
    val act = LocalContext.current as? android.app.Activity
    BackHandler { if (!nav.back()) act?.moveTaskToBack(true) }
    val ctx = LocalContext.current
    var rcRev by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Remote.restore(ctx) }; rcRev++
        while (true) { if (kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Remote.refresh(ctx) }) rcRev++; kotlinx.coroutines.delay(180_000) }
    }
    rcRev.let { }
    if (a.role == "admin") LaunchedEffect(a) { if (!kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { AdminAuth.stillValid(ctx, a) }) onLogout() }
    val tabs = tabsFor(a)
    val op = AppState.open
    LaunchedEffect(a.uid) { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { try { Devices.register(ctx, a.uid) } catch (_: Throwable) {} } }
    LaunchedEffect(op) {
        val (k, tag) = op ?: return@LaunchedEffect
        AppState.open = null
        when {
            tag.startsWith("chat:") -> { val g = tag.removePrefix("chat:"); nav.go(Route("room", g, if (g.startsWith("d")) (if (g.startsWith("dsup_")) "الدعم" else "محادثة خاصة") else ChatApi.roomName(g))) }
            tag.startsWith("user:") -> { val x = tag.removePrefix("user:").split('\u0001'); nav.go(Route("user", x[0], x.getOrElse(1) { "" })) }
            tag.startsWith("ginfo:") -> { val g = tag.removePrefix("ginfo:"); nav.go(Route("ginfo", g, ChatApi.roomName(g))) }
            tag.startsWith("chan:") -> { val id = tag.removePrefix("chan:"); nav.go(Route("chan", id, Store.recs.firstOrNull { it.id == id }?.s("cn") ?: "القناة")) }
            tag.startsWith("plan:") -> nav.go(Route("plans"))
            tag.startsWith("ann:") || tag.startsWith("imp:") -> nav.go(Route("anns"))
            tag.startsWith("rec:") -> nav.go(Route("grades"))
            tag.startsWith("post:") -> nav.go(Route("post", tag.removePrefix("post:").removePrefix("r")))
            tag.startsWith("sch:") || tag.startsWith("day:") -> nav.go(Route("sched"))
            tag.startsWith("cc:") -> nav.go(Route("chats"))
            k == "update" -> nav.go(Route("settings"))
        }
    }
    Box(Modifier.fillMaxSize()) {
    WarmBg {
        val top = nav.stack.lastOrNull()
        AnimatedContent(top ?: Route("tab:" + nav.tab), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "nav") { r ->
            key(ver) {
                if (r.k.startsWith("tab:")) TabScreen(tabs[r.k.removePrefix("tab:").toInt()].key, a, nav, dark, onDark, onLogout)
                else PageScreen(r, a, nav, dark, onDark, onLogout)
            }
        }
        if (top == null || (top.k != "room" && top.k != "chan" && top.k != "hd")) TabBar(tabs, if (top == null) nav.tab else -1) { nav.stack.clear(); nav.tab = it }
    }
    ViewerOverlay()
    ComposerOverlay(a)
        CallOverlay(a)
        GroupCallOverlay(a)
        MinPill()
    }
}

@Composable
fun TabScreen(key: String, a: Account, nav: Nav, dark: Boolean, onDark: (Boolean) -> Unit, onLogout: () -> Unit) = when (key) {
    "home" -> if (a.role == "admin") AdminHome(a, nav) else Home(a, nav)
    "manage" -> AdminPanel(a, nav, null)
    "handouts" -> HandoutsPage(a, nav, null)
    "school" -> SchoolPage(null, a.role == "admin")
    "sched" -> SchedulePage(a, null)
    "chats" -> ChatsPage(a, nav, null)
    "grades" -> GradesPage(a, null)
    "plans" -> PlansPage(a, null)
    else -> MorePage(a, nav)
}

@Composable
fun PageScreen(r: Route, a: Account, nav: Nav, dark: Boolean, onDark: (Boolean) -> Unit, onLogout: () -> Unit) {
    val back = { nav.back(); Unit }
    when (r.k) {
        "sched" -> SchedulePage(a, back)
        "grades" -> GradesPage(a, back)
        "absence" -> AbsencePage(a, back)
        "plans" -> PlansPage(a, back)
        "anns" -> AnnsPage(a, back)
        "school" -> SchoolPage(back, a.role == "admin")
        "chats" -> ChatsPage(a, nav, back)
        "dms" -> PrivateChatsPage(a, nav, back)
        "room" -> ChatRoom(a, r.arg, r.title, back)
        "chan" -> ChannelPage(a, r.arg, r.title, back)
        "ministry" -> MinistryPage(a, nav, back)
        "min" -> MinistryView(r.arg, r.title, back)
        "more" -> MorePage(a, nav, back)
        "elearn" -> ELearnPage(a, nav, back)
        "gmem" -> MembersPage(r.arg, r.title, back)
        "ctl" -> if (Ctl.SOON) { val c = androidx.compose.ui.platform.LocalContext.current; LaunchedEffect(Unit) { Notifier.soon(c); back() } } else StudyControlPage(a, back)
        "settings" -> SettingsPage(a, dark, onDark, onLogout, back, nav)
        "handouts" -> HandoutsPage(a, nav, back)
        "hd" -> HandoutView(a, r.arg, r.title, back)
        "manage" -> AdminPanel(a, nav, back)
        "ad_st" -> AdminPeople(a, false, back)
        "ad_te" -> AdminPeople(a, true, back)
        "ad_status" -> AdminStatus(a, back)
        "ad_sched" -> AdminSchedule(a, back)
        "ad_ann" -> AdminAnns(a, back)
        "ad_days" -> AdminDays(back)
        "ad_ver" -> AdminVerify(a, back)
        "ad_page" -> AdminSchoolPage(back)
        "ad_acc" -> AdminAccounts(a, nav, back)
        "ad_pass" -> AdminPassword(a, back)
        "ad_rec:g" -> AdminRecords(a, "g", back)
        "ad_rec:a" -> AdminRecords(a, "a", back)
        "ad_rec:lp" -> AdminRecords(a, "lp", back)
        "account" -> AccountPage(a, back)
        "reports" -> ReportsPage(a, back)
        "evals" -> EvalsPage(a, back)
        "kid" -> KidPage(a, back)
        "mkch" -> MakeChannelPage(a, nav, back)
        "support" -> SupportPage(a, nav, back)
        "cset" -> ChatSettingsPage(a, back)
        "ad_posts" -> AdminPosts(a, back)
        "ad_groups" -> AdminGroups(a, nav, back)
        "ad_ch" -> AdminChannels(a, nav, back)
        "ad_backup" -> AdminBackup(a, back)
        "ginfo" -> GroupInfoPage(a, r.arg, nav, back)
        "user" -> UserProfilePage(a, r.arg, r.title, nav, back)
        "gedit" -> GroupEditPage(r.arg, back)
        "post" -> PostPage(r.arg, back)
        "ad_level" -> AdminLevel(a, back)
        "priv" -> PrivacyPage(a, back)
        "devices" -> DevicesPage(a, back)
        "appperm" -> AppPermPage(back)
        "xgr" -> ExtraGradesPage(a, back)
        "tools" -> ToolsPage(a, back)
        "friends" -> FriendsPage(a, nav, back)
        else -> Scroll { PageHead(r.title, "", back) }
    }
}

/** حاوية صفحة قابلة للتمرير مع مساحة للشريط السفلي */
@Composable
fun Scroll(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 16.dp).navigationBarsPadding().padding(top = 10.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

@Composable
fun BoxScope.TabBar(tabs: List<TabDef>, sel: Int, onSel: (Int) -> Unit) {
    val p = P
    /* شريط سفلي ثابت بأسلوب Duet: خط رفيع بالأعلى، أيقونة وتحتها الاسم، والمختار داخل كبسولة */
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(if (p.dark) Color(0xFF262624) else Color(0xFFFFFFFF))) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.glb))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().heightIn(min = 68.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { i, t ->
                val on = i == sel
                val src = remember { MutableInteractionSource() }
                val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .88f)
                val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
                Column(Modifier.weight(1f).padding(vertical = 8.dp).clickable(src, null) { if (!on) hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); onSel(i) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.size(width = 56.dp, height = 32.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(RoundedCornerShape(16.dp))
                        .then(if (on) Modifier.background(p.acc.copy(alpha = if (p.dark) .18f else .14f)) else if (pressed) Modifier.background(p.sep) else Modifier), contentAlignment = Alignment.Center) {
                        Icon(t.icon, t.label, tint = if (on) p.acc else p.tx2, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    T(t.label, 11.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) p.acc else p.tx2, lines = 1, align = TextAlign.Center)
                }
            }
        }
    }
}

fun todayName(): String {
    val d = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")[d - 1]
}

fun greet(): String { val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); return if (h < 12) "صباح الخير،" else "مساء الخير،" }

@Composable
fun Home(a: Account, nav: Nav) {
    val p = P
    val grade = a.grade
    var week by remember { mutableStateOf(false) }
    Scroll {
        // ترويسة بأسلوب Duet: ترحيب كبير + زر الإشعارات
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                T(greet().trimEnd('،', ','), 14.sp, FontWeight.SemiBold, p.tx2)
                T("أهلاً، " + a.first, 28.sp, FontWeight.ExtraBold, lh = 38.sp)
                if (a.role == "parent" && a.child.isNotEmpty()) T("ولي أمر الطالب: " + a.child, 13.sp, FontWeight.SemiBold, p.tx2)
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(p.gl2).border(1.dp, p.glb, CircleShape).tap { nav.go(Route("anns")) }, contentAlignment = Alignment.Center) {
                Icon(Ic.bell, "الإشعارات", tint = p.tx, modifier = Modifier.size(22.dp))
            }
        }
        Remote.banner?.let { (bt, bd) -> Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(Ic.mega, Tints[3 % Tints.size].first, Tints[3 % Tints.size].second, 40.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(bt, 16.sp, FontWeight.ExtraBold); if (bd.isNotBlank()) T(bd, 13.sp, FontWeight.SemiBold, p.tx2) }
            }
        } }
        if (Remote.maint.isNotBlank()) Glass(Modifier.fillMaxWidth()) { T(Remote.maint, 14.sp, FontWeight.Bold, Color(0xFFC0392B)) }
        UpdateCard(auto = true)
        if (a.role == "parent") { val cx = androidx.compose.ui.platform.LocalContext.current
            Glass(Modifier.fillMaxWidth().alpha(if (Ctl.SOON) .55f else 1f), onClick = { if (Ctl.SOON) Notifier.soon(cx) else nav.go(Route("ctl")) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(Ic.lock, Tints[1].first, Tints[1].second, 44.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { T("تحكم الدراسي", 18.sp, FontWeight.ExtraBold); T(if (Ctl.SOON) "قريباً" else "الوضع الآمن، وقت الدراسة، وقفل تطبيقات جهاز ابنك", 13.sp, FontWeight.SemiBold, p.tx2) }
                    if (Ctl.SOON) Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(50)).background(p.gl2).padding(horizontal = 12.dp, vertical = 5.dp)) { T("قريباً", 13.sp, FontWeight.ExtraBold, p.acc) }
                    else Icon(Ic.chev, null, tint = p.tx3, modifier = Modifier.size(20.dp))
                }
            }
        }
        // اليوم / هذا الأسبوع
        DaySwitch(week) { week = it }
        // أزرار سريعة دائرية (بدون تكرار أزرار الشريط السفلي)
        val quick = when (a.role) {
            "teacher" -> listOf(Triple("الدرجات", Ic.star, "grades"), Triple("الغيابات", Ic.absent, "absence"), Triple("الدراسة الإلكترونية", Ic.cap, "elearn"), Triple("صفحة المدرسة", Ic.school, "school"))
            "student" -> listOf(Triple("الغيابات", Ic.absent, "absence"), Triple("التحاضير", Ic.clip, "plans"), Triple("الملازم", Ic.file, "handouts"), Triple("الدراسة الإلكترونية", Ic.cap, "elearn"))
            else -> listOf(Triple("الغيابات", Ic.absent, "absence"), Triple("التحاضير", Ic.clip, "plans"), Triple("الملازم", Ic.file, "handouts"), Triple("صفحة المدرسة", Ic.school, "school"))
        }.filter { it.third !in Remote.hide }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            quick.forEach { q -> RoundAction(q.first, q.second, Modifier.weight(1f)) { nav.go(Route(q.third)) } }
        }
        T("حصص اليوم", 17.sp, FontWeight.ExtraBold)
        if (week) WeekList(grade, nav) else TodayList(grade, nav)
        val anns = annsFor(a)
        AnnRow(anns.firstOrNull()?.title ?: "") { nav.go(Route("anns")) }
    }
}

/** مفتاح اليوم / هذا الأسبوع */
@Composable
fun DaySwitch(week: Boolean, onSel: (Boolean) -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Row(Modifier.fillMaxWidth().height(46.dp).clip(sh).background(p.gl).border(1.dp, p.glb, sh).padding(4.dp)) {
        listOf(false to "اليوم", true to "هذا الأسبوع").forEach { (w, lab) ->
            val on = week == w
            Box(Modifier.weight(1f).fillMaxHeight().clip(sh).then(if (on) Modifier.background(p.field) else Modifier).tap { onSel(w) }, contentAlignment = Alignment.Center) {
                T(lab, 14.sp, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, if (on) p.tx else p.tx2)
            }
        }
    }
}

/** زر دائري مع اسمه تحته، ينضغط بنعومة */
@Composable
fun RoundAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = P
    val src = remember { MutableInteractionSource() }; val pressed by src.collectIsPressedAsState(); val sc = pressScale(pressed, .9f)
    val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    LaunchedEffect(pressed) { if (pressed) hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) }
    Column(modifier.clickable(src, null) { onClick() }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(60.dp).graphicsLayer { scaleX = sc; scaleY = sc }.clip(CircleShape).background(if (pressed) p.field else p.gl).border(1.dp, p.glb, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = p.acc, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        T(label, 12.sp, FontWeight.Bold, p.tx2, lines = 2, align = TextAlign.Center, lh = 16.sp)
    }
}

/** صف حصة واحدة */
@Composable
fun LessonRow(n: Int, name: String, first: Boolean, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(18.dp)
    Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(sh).background(if (first) p.field else p.gl).border(1.dp, if (first) p.acc else p.glb, sh).tap { onClick() }.padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        T(name, 16.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f), lines = 1)
        if (first) Box(Modifier.clip(RoundedCornerShape(50)).background(p.acc).padding(horizontal = 10.dp, vertical = 2.dp)) { T("الأولى", 11.5.sp, FontWeight.ExtraBold, if (p.dark) Color(0xFF1F1E1D) else Color.White) }
        Spacer(Modifier.width(10.dp))
        T("الحصة $n", 13.sp, FontWeight.Bold, p.tx2)
    }
}

@Composable
fun TodayList(grade: String, nav: Nav) {
    val p = P; val day = todayName()
    val lessons = Store.school?.schedule?.get(grade)?.get(day)?.filter { it.isNotBlank() } ?: emptyList()
    val hol = Store.school?.days?.get(day)
    if (hol?.first == "holiday") Empty("عطلة" + (if (hol.second.isNotEmpty()) " — " + hol.second else ""))
    else if (lessons.isEmpty()) Empty(if (day == "الجمعة" || day == "السبت") "عطلة نهاية الأسبوع" else "لا يوجد جدول منشور لهذا اليوم")
    else lessons.forEachIndexed { i, s -> LessonRow(i + 1, s, i == 0) { nav.go(Route("sched")) } }
}

@Composable
fun WeekList(grade: String, nav: Nav) {
    val p = P; val today = todayName(); val sh = RoundedCornerShape(18.dp)
    listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس").forEach { d ->
        val ls = Store.school?.schedule?.get(grade)?.get(d)?.filter { it.isNotBlank() } ?: emptyList()
        val on = d == today
        Column(Modifier.fillMaxWidth().clip(sh).background(if (on) p.field else p.gl).border(1.dp, if (on) p.acc else p.glb, sh).tap { nav.go(Route("sched")) }.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                T(d, 16.sp, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                T(if (ls.isEmpty()) "—" else "${ls.size} حصص", 13.sp, FontWeight.Bold, p.tx2)
            }
            if (ls.isNotEmpty()) T(ls.joinToString(" · "), 13.sp, FontWeight.SemiBold, p.tx2, lines = 2)
        }
    }
}

/** صف الإعلانات: آخر إعلان بسطر واحد */
@Composable
fun AnnRow(last: String, onClick: () -> Unit) {
    val p = P; val sh = RoundedCornerShape(50)
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(sh).background(p.gl).border(1.dp, p.glb, sh).tap { onClick() }.padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Ic.mega, null, tint = p.acc, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            T("الإعلانات", 14.5.sp, FontWeight.ExtraBold)
            if (last.isNotBlank()) T(last, 12.5.sp, FontWeight.SemiBold, p.tx2, lines = 1)
        }
        Icon(Ic.chev, null, tint = p.tx3, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun TodayCard(grade: String, nav: Nav) {
    val p = P; val day = todayName()
    val lessons = Store.school?.schedule?.get(grade)?.get(day)?.filter { it.isNotBlank() } ?: emptyList()
    Glass(Modifier.fillMaxWidth(), onClick = { nav.go(Route("sched")) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(Ic.cal, Tints[0].first, Tints[0].second, 40.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { T("حصص اليوم", 17.sp, FontWeight.ExtraBold); T(day + (if (grade.isNotEmpty()) " · " + gradeName(grade) else ""), 13.sp, FontWeight.SemiBold, p.tx2) }
            Icon(Ic.chev, null, tint = p.tx3, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        val hol = Store.school?.days?.get(day)
        if (hol?.first == "holiday") T("عطلة" + (if (hol.second.isNotEmpty()) " — " + hol.second else ""), 15.sp, FontWeight.ExtraBold, p.acc)
        else if (lessons.isEmpty()) T(if (day == "الجمعة" || day == "السبت") "عطلة نهاية الأسبوع" else "لا يوجد جدول منشور لهذا اليوم", 14.sp, FontWeight.SemiBold, p.tx2)
        else lessons.forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(p.field), contentAlignment = Alignment.Center) { T("${i + 1}", 13.sp, FontWeight.ExtraBold, p.acc) }
                Spacer(Modifier.width(10.dp)); T(s, 15.sp, FontWeight.Bold)
            }
        }
    }
}

@Composable
fun MorePage(a: Account, nav: Nav, back: (() -> Unit)? = null) {
    Scroll {
        PageHead("المزيد", "", back)
        Glass(Modifier.fillMaxWidth(), pad = 14.dp, onClick = { nav.go(Route("account")) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(a.uid, a.name, 54.dp, admin = a.role == "admin")
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(a.name, 17.sp, FontWeight.ExtraBold, lines = 1); T(a.roleName + (if (a.grade.isNotEmpty()) " · " + gradeName(a.grade) else ""), 13.5.sp, FontWeight.SemiBold, P.tx2) }
                Icon(Ic.chev, null, tint = P.tx3, modifier = Modifier.size(20.dp))
            }
        }
        val items = if (a.role == "admin") listOf(Triple("المحادثات الخاصة", Ic.chat, "dms"), Triple("لوحة الإدارة", Ic.shield, "manage"), Triple("الدراسة الإلكترونية", Ic.cap, "elearn"), Triple("الإعلانات", Ic.mega, "anns"), Triple("الملازم", Ic.file, "handouts"), Triple("الأسئلة الوزارية", Ic.book, "ministry"), Triple("بلاغات الطلبة", Ic.shield, "reports"))
        else buildList {
            add(Triple("المحادثات الخاصة", Ic.chat, "dms")); if (a.role != "parent") add(Triple("الدراسة الإلكترونية", Ic.cap, "elearn")); add(Triple("الجدول الأسبوعي", Ic.cal, "sched")); add(Triple("الغيابات", Ic.absent, "absence"))
            if (a.role == "teacher") { add(Triple("الدرجات", Ic.star, "grades")); add(Triple("التحاضير", Ic.clip, "plans")); add(Triple("تقييم الطلاب", Ic.badge, "evals")); add(Triple("إنشاء قناة مادة", Ic.channel, "mkch")); add(Triple("بلاغات الطلبة", Ic.shield, "reports")) } else { add(Triple("تفاصيل الطالب", Ic.user, "kid")); if (a.role == "parent") add(Triple(if (Ctl.SOON) "تحكم الدراسي (قريباً)" else "تحكم الدراسي", Ic.lock, "ctl")); add(Triple("التحاضير", Ic.clip, "plans")) }
            add(Triple("الإعلانات", Ic.mega, "anns")); add(Triple("الملازم", Ic.file, "handouts")); add(Triple("الأسئلة الوزارية", Ic.book, "ministry")); add(Triple("صفحة المدرسة", Ic.school, "school"))
        }
        ButtonList(items.mapIndexed { i, t -> Row3(t.first, t.second, i) { nav.go(Route(t.third)) } })
        T("أخرى", 17.sp, FontWeight.ExtraBold, P.tx2)
        ButtonList(buildList { if (a.role != "admin") add(Row3("أدوات مفيدة للطلبة", Ic.book, 4, "المترجم") { nav.go(Route("tools")) }); add(Row3("الدعم", Ic.phone, 6) { nav.go(Route("support")) }); add(Row3("الإعدادات", Ic.gear, 7) { nav.go(Route("settings")) }) })
    }
}

class Row3(val title: String, val icon: ImageVector, val tint: Int, val sub: String = "", val trailing: (@Composable () -> Unit)? = null, val img: String? = null, val onClick: (() -> Unit)?)

/** أزرار منفصلة بينها فراغ (كل زر بطاقة) */
@Composable
fun ButtonList(rows: List<Row3>) {
    val p = P
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { r ->
            Glass(Modifier.fillMaxWidth(), pad = 6.dp, onClick = r.onClick) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    val t = Tints[r.tint % Tints.size]; if (r.img != null) Avatar(r.img, r.title, 46.dp) else Badge(r.icon, t.first, t.second, 44.dp); Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) { T(r.title, 16.5.sp, FontWeight.ExtraBold, lines = 2); if (r.sub.isNotEmpty()) T(r.sub, 13.sp, FontWeight.SemiBold, p.tx2, lines = 2) }
                    if (r.trailing != null) r.trailing.invoke() else if (r.onClick != null) Icon(Ic.chev, null, tint = p.tx3, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ListCard(rows: List<Row3>) {
    val p = P
    Glass(Modifier.fillMaxWidth(), pad = 6.dp) {
        rows.forEachIndexed { i, r ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).then(if (r.onClick != null) Modifier.tap { r.onClick.invoke() } else Modifier)
                .padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                val t = Tints[r.tint % Tints.size]; if (r.img != null) Avatar(r.img, r.title, 44.dp) else Badge(r.icon, t.first, t.second, 38.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { T(r.title, 16.sp, FontWeight.Bold, lines = 2); if (r.sub.isNotEmpty()) T(r.sub, 13.sp, FontWeight.SemiBold, p.tx2, lines = 2) }
                if (r.trailing != null) r.trailing.invoke() else if (r.onClick != null) Icon(Ic.chev, null, tint = p.tx3, modifier = Modifier.size(18.dp))
            }
            if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 60.dp, end = 10.dp).height(1.dp).background(p.sep))
        }
    }
}

/** صورة دائرية: صورة الكروب/القناة/الشخص، وإذا ما موجودة شعار المدرسة (للكروبات) أو أول حرف */
@Composable
fun Avatar(img: String, name: String, size: androidx.compose.ui.unit.Dp = 44.dp, logo: Boolean = true) {
    val p = P
    Box(Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape).background(if (img.isEmpty() && !logo) Tints[((name.firstOrNull()?.code ?: 0) % Tints.size)].first else androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
        if (img.isNotEmpty()) NetImage(img, Modifier.fillMaxSize())
        else if (logo) { val l = Store.school?.logo ?: ""; if (l.isNotEmpty()) NetImage(l, Modifier.fillMaxSize()) else androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.school_logo), null, Modifier.fillMaxSize().padding(size * .12f)) }
        else T(name.trim().take(1), (size.value * .42f).sp, FontWeight.ExtraBold, androidx.compose.ui.graphics.Color.White)
    }
}
