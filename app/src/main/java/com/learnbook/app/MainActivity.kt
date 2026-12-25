package com.learnbook.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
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
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import com.learnbook.app.data.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private val Bg = Color(0xFF0C0D14)
private val Panel = Color(0xFF171925)
private val Panel2 = Color(0xFF202337)
private val Purple = Color(0xFF9B87F5)
private val Muted = Color(0xFF9AA0B5)
private val White = Color(0xFFF2F1FA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = LearnbookDatabase.get(this).dao()
        setContent { LearnbookApp(dao) }
    }
}

@Composable
fun LearnbookApp(dao: LearnbookDao) {
    val subjects by dao.subjects().collectAsStateWithLifecycle(emptyList())
    val modules by dao.modules().collectAsStateWithLifecycle(emptyList())
    val lessons by dao.lessons().collectAsStateWithLifecycle(emptyList())
    val questions by dao.questions().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var page by remember { mutableStateOf("Home") }
    var selectedSubject by remember { mutableStateOf(0L) }
    var selectedModule by remember { mutableStateOf(0L) }
    var selectedLesson by remember { mutableStateOf(0L) }
    var search by remember { mutableStateOf("") }
    var dialog by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var darkMode by remember { mutableStateOf(true) }
    var readerTab by remember { mutableStateOf("Read") }
    var quizQuestion by remember { mutableStateOf("") }
    var quizAnswer by remember { mutableStateOf("") }

    val currentLesson = lessons.firstOrNull { it.id == selectedLesson }
    val currentSubject = subjects.firstOrNull { it.id == selectedSubject }
    val currentModule = modules.firstOrNull { it.id == selectedModule }
    val lastLesson = lessons.maxByOrNull { it.updatedAt }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            val root = JSONObject()
            root.put("format", "learnbook-backup")
            root.put("version", 1)
            root.put("subjects", JSONArray(subjects.map { JSONObject().put("id",it.id).put("title",it.title).put("description",it.description).put("createdAt",it.createdAt) }))
            root.put("modules", JSONArray(modules.map { JSONObject().put("id",it.id).put("subjectId",it.subjectId).put("title",it.title).put("description",it.description).put("position",it.position) }))
            root.put("lessons", JSONArray(lessons.map { JSONObject().put("id",it.id).put("moduleId",it.moduleId).put("title",it.title).put("content",it.content).put("personalNotes",it.personalNotes).put("completed",it.completed).put("bookmarked",it.bookmarked).put("lastPosition",it.lastPosition).put("attachments",it.attachments).put("reviewAt",it.reviewAt).put("updatedAt",it.updatedAt).put("position",it.position) }))
            root.put("questions", JSONArray(questions.map { JSONObject().put("id",it.id).put("lessonId",it.lessonId).put("question",it.question).put("answer",it.answer) }))
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(root.toString(2)) }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val root = JSONObject(reader.readText())
                    require(root.optString("format") == "learnbook-backup") { "This is not a LEARNBOOK backup." }
                    dao.clearQuestions(); dao.clearLessons(); dao.clearModules(); dao.clearSubjects()
                    val s = root.optJSONArray("subjects") ?: JSONArray()
                    for (i in 0 until s.length()) {
                        val o=s.getJSONObject(i)
                        dao.restoreSubject(Subject(id=o.optLong("id"),title=o.optString("title"),description=o.optString("description"),createdAt=o.optLong("createdAt")))
                    }
                    val m = root.optJSONArray("modules") ?: JSONArray()
                    for (i in 0 until m.length()) {
                        val o=m.getJSONObject(i)
                        dao.restoreModule(Module(id=o.optLong("id"),subjectId=o.optLong("subjectId"),title=o.optString("title"),description=o.optString("description"),position=o.optInt("position")))
                    }
                    val ls = root.optJSONArray("lessons") ?: JSONArray()
                    for (i in 0 until ls.length()) {
                        val o=ls.getJSONObject(i)
                        dao.restoreLesson(Lesson(id=o.optLong("id"),moduleId=o.optLong("moduleId"),title=o.optString("title"),content=o.optString("content"),personalNotes=o.optString("personalNotes"),completed=o.optBoolean("completed"),bookmarked=o.optBoolean("bookmarked"),lastPosition=o.optInt("lastPosition"),attachments=o.optString("attachments"),reviewAt=o.optLong("reviewAt"),updatedAt=o.optLong("updatedAt"),position=o.optInt("position")))
                    }
                    val qs = root.optJSONArray("questions") ?: JSONArray()
                    for (i in 0 until qs.length()) {
                        val o=qs.getJSONObject(i)
                        dao.restoreQuestion(QuizQuestion(id=o.optLong("id"),lessonId=o.optLong("lessonId"),question=o.optString("question"),answer=o.optString("answer")))
                    }
                }
            } catch (_: Exception) { }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = if (darkMode) Bg else Color(0xFFF5F4FA),
            surface = if (darkMode) Panel else Color.White,
            primary = Purple,
            onBackground = if (darkMode) White else Color(0xFF171925),
            onSurface = if (darkMode) White else Color(0xFF171925)
        )
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = White) {
                    listOf("Home","Library","Bookmarks","Search","Settings").forEach { item ->
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = { Icon(when(item) {
                                "Home" -> Icons.Default.Home
                                "Library" -> Icons.Default.MenuBook
                                "Bookmarks" -> Icons.Default.Bookmark
                                "Search" -> Icons.Default.Search
                                else -> Icons.Default.Settings
                            }, null) },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor=Purple,selectedTextColor=Purple,indicatorColor=Panel2,unselectedIconColor=Muted,unselectedTextColor=Muted)
                        )
                    }
                }
            },
            floatingActionButton = {
                if (page == "Library" || page == "Home") {
                    FloatingActionButton(onClick = { dialog = "subject"; titleInput=""; descInput="" }, containerColor=Purple, contentColor=Bg) {
                        Icon(Icons.Default.Add, "Add")
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=18.dp)) {
                when(page) {
                    "Home" -> HomeScreen(
                        subjects, modules, lessons, lastLesson,
                        onContinue = { l -> scope.launch { dao.updateLesson(l.copy(updatedAt=System.currentTimeMillis())) }; selectedLesson=l.id; selectedModule=l.moduleId; selectedSubject=modules.firstOrNull{it.id==l.moduleId}?.subjectId ?: 0L; page="Reader" },
                        onOpenSubject = { selectedSubject=it.id; page="Library" },
                        onNew = { dialog="subject"; titleInput=""; descInput="" }
                    )
                    "Library" -> LibraryScreen(
                        subjects,modules,lessons,selectedSubject,selectedModule,
                        onSubject={selectedSubject=it;selectedModule=0},
                        onModule={selectedModule=it;page="Module"},
                        onLesson={id -> selectedLesson=id; scope.launch { lessons.firstOrNull{it.id==id}?.let { dao.updateLesson(it.copy(updatedAt=System.currentTimeMillis())) } }; page="Reader"},
                        onAddSubject={dialog="subject";titleInput="";descInput=""},
                        onAddModule={dialog="module";titleInput="";descInput=""},
                        onAddLesson={dialog="lesson";titleInput="";descInput=""}
                    )
                    "Module" -> ModuleScreen(
                        currentModule, lessons.filter{it.moduleId==selectedModule},
                        onBack={page="Library"}, onLesson={id -> selectedLesson=id; scope.launch { lessons.firstOrNull{it.id==id}?.let { dao.updateLesson(it.copy(updatedAt=System.currentTimeMillis())) } }; page="Reader"},
                        onAdd={dialog="lesson";titleInput="";descInput=""}
                    )
                    "Reader" -> ReaderScreen(
                        currentLesson, readerTab,
                        onBack={page="Module"},
                        onTab={readerTab=it},
                        onEdit={page="Editor"},
                        onToggleBookmark={ l -> scope.launch { dao.updateLesson(l.copy(bookmarked=!l.bookmarked,updatedAt=System.currentTimeMillis())) } },
                        onToggleComplete={ l -> scope.launch { dao.updateLesson(l.copy(completed=!l.completed,updatedAt=System.currentTimeMillis())) } },
                        onNotes={ note ->
                            currentLesson?.let { lesson ->
                                scope.launch {
                                    dao.updateLesson(lesson.copy(personalNotes=note, updatedAt=System.currentTimeMillis()))
                                }
                            }
                        },
                        onProgress={ l,p -> scope.launch { dao.updateLesson(l.copy(lastPosition=p,updatedAt=System.currentTimeMillis())) } },
                        questions=questions.filter{it.lessonId==selectedLesson},
                        question=quizQuestion, answer=quizAnswer,
                        onQuestionChange={quizQuestion=it},onAnswerChange={quizAnswer=it},
                        onAddQuestion={ l -> if(quizQuestion.isNotBlank()) { scope.launch { dao.addQuestion(QuizQuestion(lessonId=l.id,question=quizQuestion,answer=quizAnswer)) };quizQuestion="";quizAnswer="" } }
                    )
                    "Editor" -> EditorScreen(
                        currentLesson,
                        onBack={page="Reader"},
                        onSave={ l,t,c,n -> scope.launch { dao.updateLesson(l.copy(title=t,content=c,personalNotes=n,updatedAt=System.currentTimeMillis())) };page="Reader" }
                    )
                    "Bookmarks" -> SimpleLessonList("Saved lessons",lessons.filter{it.bookmarked},onLesson={l -> selectedLesson=l.id; scope.launch { dao.updateLesson(l.copy(updatedAt=System.currentTimeMillis())) }; page="Reader"})
                    "Search" -> {
                        Spacer(Modifier.height(22.dp))
                        Text("Search your knowledge",fontSize=25.sp,fontWeight=FontWeight.Bold,color=White)
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(search,{search=it},Modifier.fillMaxWidth(),placeholder={Text("Search subjects, modules and lessons…")},singleLine=true)
                        val found=lessons.filter{search.isNotBlank() && (it.title.contains(search,true)||it.content.contains(search,true)||it.personalNotes.contains(search,true))}
                        LazyColumn { items(found){ LessonRow(it,onClick={selectedLesson=it.id; scope.launch { dao.updateLesson(it.copy(updatedAt=System.currentTimeMillis())) }; page="Reader"}) } }
                    }
                    "Settings" -> SettingsScreen(darkMode,{darkMode=it},{exportLauncher.launch("learnbook-backup.json")},{importLauncher.launch(arrayOf("application/json"))})
                }
            }
        }
    }

    if (dialog.isNotEmpty()) {
        AlertDialog(
            onDismissRequest={dialog=""},
            containerColor=Panel,
            title={Text(when(dialog){"subject"->"New subject";"module"->"New module";else->"New lesson"},color=White)},
            text={
                Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(titleInput,{titleInput=it},label={Text("Title")},singleLine=true)
                    OutlinedTextField(descInput,{descInput=it},label={Text(if(dialog=="lesson")"Short description (optional)" else "Description")},minLines=2)
                }
            },
            confirmButton={
                TextButton(onClick={
                    if(titleInput.isNotBlank()) scope.launch {
                        when(dialog) {
                            "subject" -> dao.addSubject(Subject(title=titleInput,description=descInput))
                            "module" -> if(selectedSubject!=0L) dao.addModule(Module(subjectId=selectedSubject,title=titleInput,description=descInput,position=modules.count{it.subjectId==selectedSubject}))
                            "lesson" -> if(selectedModule!=0L) dao.addLesson(Lesson(moduleId=selectedModule,title=titleInput,content=descInput,position=lessons.count{it.moduleId==selectedModule}))
                        }
                    }
                    dialog=""
                }) { Text("Create",color=Purple) }
            },
            dismissButton={TextButton(onClick={dialog=""}){Text("Cancel",color=Muted)}}
        )
    }
}

@Composable
fun HomeScreen(subjects:List<Subject>,modules:List<Module>,lessons:List<Lesson>,last:Lesson?,onContinue:(Lesson)->Unit,onOpenSubject:(Subject)->Unit,onNew:()->Unit) {
    Spacer(Modifier.height(26.dp))
    Text("LEARNBOOK",color=Purple,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=2.sp)
    Spacer(Modifier.height(10.dp))
    Text("Your knowledge,\nyour own library.",fontSize=29.sp,lineHeight=35.sp,fontWeight=FontWeight.Bold,color=White)
    Spacer(Modifier.height(7.dp))
    Text("Keep learning. One lesson at a time.",color=Muted,fontSize=14.sp)
    Spacer(Modifier.height(22.dp))
    if(last!=null) {
        Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth().clickable{onContinue(last)}) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.History,null,tint=Purple); Spacer(Modifier.width(8.dp)); Text("PICK UP WHERE YOU LEFT OFF",fontSize=10.sp,color=Purple,fontWeight=FontWeight.Bold) }
                Spacer(Modifier.height(12.dp))
                Text(last.title,color=White,fontWeight=FontWeight.Bold,fontSize=19.sp)
                Text("Continue reading your last opened lesson",color=Muted,fontSize=12.sp)
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment=Alignment.CenterVertically) {
                    LinearProgressIndicator(progress={if(last.completed) 1f else 0.25f},modifier=Modifier.weight(1f).height(6.dp),color=Purple,trackColor=Panel2)
                    Spacer(Modifier.width(10.dp)); Text(if(last.completed)"Completed" else "Continue →",color=Purple,fontSize=12.sp)
                }
            }
        }
    } else {
        Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(22.dp),modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text("Start your learning library",color=White,fontWeight=FontWeight.Bold,fontSize=18.sp)
                Text("Create a subject, add modules, then build detailed lessons.",color=Muted,fontSize=13.sp)
                Spacer(Modifier.height(12.dp))
                Button(onClick=onNew,colors=ButtonDefaults.buttonColors(containerColor=Purple,contentColor=Bg)){Text("Create your first subject")}
            }
        }
    }
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        StatCard("SUBJECTS",subjects.size.toString(),Modifier.weight(1f))
        StatCard("MODULES",modules.size.toString(),Modifier.weight(1f))
        StatCard("LESSONS",lessons.size.toString(),Modifier.weight(1f))
    }
    Spacer(Modifier.height(24.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
        Text("Your library",fontSize=20.sp,fontWeight=FontWeight.Bold,color=White)
        Text("${subjects.size} subjects",fontSize=12.sp,color=Muted)
    }
    Spacer(Modifier.height(10.dp))
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        items(subjects) { s ->
            Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().clickable{onOpenSubject(s)}) {
                Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).background(Panel2,RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.MenuBook,null,tint=Purple)}
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(s.title,color=White,fontWeight=FontWeight.SemiBold); Text("${modules.count{it.subjectId==s.id}} modules · ${lessons.count{l->modules.any{it.id==l.moduleId&&it.subjectId==s.id}}} lessons",color=Muted,fontSize=12.sp) }
                    Icon(Icons.Default.ChevronRight,null,tint=Muted)
                }
            }
        }
    }
}

@Composable
fun StatCard(label:String,value:String,modifier:Modifier=Modifier) {
    Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(13.dp)) { Text(value,fontSize=23.sp,fontWeight=FontWeight.Bold,color=White); Text(label,fontSize=9.sp,color=Muted,letterSpacing=1.sp) }
    }
}

@Composable
fun LibraryScreen(subjects:List<Subject>,modules:List<Module>,lessons:List<Lesson>,subjectId:Long,moduleId:Long,onSubject:(Long)->Unit,onModule:(Long)->Unit,onLesson:(Long)->Unit,onAddSubject:()->Unit,onAddModule:()->Unit,onAddLesson:()->Unit) {
    Spacer(Modifier.height(22.dp))
    Text("Library",fontSize=27.sp,fontWeight=FontWeight.Bold,color=White)
    Text("Build and organize your learning world.",color=Muted,fontSize=13.sp)
    Spacer(Modifier.height(15.dp))
    if(subjectId==0L) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Subjects",color=White,fontWeight=FontWeight.Bold);TextButton(onClick=onAddSubject){Text("+ Subject",color=Purple)}}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)) { items(subjects){s->ItemCard(s.title,s.description.ifBlank{"${modules.count{it.subjectId==s.id}} modules"},Icons.Default.MenuBook){onSubject(s.id)} } }
    } else {
        val s=subjects.firstOrNull{it.id==subjectId}
        Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick={onSubject(0)}){Text("‹ Library",color=Purple)}}
        Text(s?.title ?: "Subject",fontSize=24.sp,fontWeight=FontWeight.Bold,color=White)
        Text(s?.description.orEmpty(),color=Muted,fontSize=13.sp)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Modules",color=White,fontWeight=FontWeight.Bold);TextButton(onClick=onAddModule){Text("+ Module",color=Purple)}}
        LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)) { items(modules.filter{it.subjectId==subjectId}){m->ItemCard(m.title,"${lessons.count{it.moduleId==m.id}} lessons",Icons.Default.Folder){onModule(m.id)} } }
    }
}

@Composable
fun ModuleScreen(module:Module?,lessons:List<Lesson>,onBack:()->Unit,onLesson:(Long)->Unit,onAdd:()->Unit) {
    Spacer(Modifier.height(18.dp)); TextButton(onClick=onBack){Text("‹ Back to library",color=Purple)}
    Text(module?.title ?: "Module",fontSize=26.sp,fontWeight=FontWeight.Bold,color=White)
    Text(module?.description.orEmpty(),color=Muted,fontSize=13.sp)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("Lessons",color=White,fontWeight=FontWeight.Bold);TextButton(onClick=onAdd){Text("+ Lesson",color=Purple)}}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)){items(lessons){LessonRow(it){onLesson(it.id)}}}
}

@Composable
fun ItemCard(title:String,subtitle:String,icon:androidx.compose.ui.graphics.vector.ImageVector,onClick:()->Unit) {
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(15.dp),modifier=Modifier.fillMaxWidth().clickable(onClick=onClick)) {
        Row(Modifier.padding(15.dp),verticalAlignment=Alignment.CenterVertically){Icon(icon,null,tint=Purple,modifier=Modifier.size(25.dp));Spacer(Modifier.width(13.dp));Column(Modifier.weight(1f)){Text(title,color=White,fontWeight=FontWeight.SemiBold);Text(subtitle,color=Muted,fontSize=12.sp)};Icon(Icons.Default.ChevronRight,null,tint=Muted)}
    }
}
@Composable
fun LessonRow(lesson:Lesson,onClick:()->Unit) {
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().clickable(onClick=onClick)) {
        Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically) {
            Icon(if(lesson.completed)Icons.Default.CheckCircle else Icons.Default.Description,null,tint=if(lesson.completed)Purple else Muted)
            Spacer(Modifier.width(11.dp));Column(Modifier.weight(1f)){Text(lesson.title,color=White,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis);Text(if(lesson.completed)"Completed" else "Not completed",color=Muted,fontSize=11.sp)}
            if(lesson.bookmarked) Icon(Icons.Default.Bookmark,null,tint=Purple)
            Icon(Icons.Default.ChevronRight,null,tint=Muted)
        }
    }
}
@Composable
fun SimpleLessonList(title:String,items:List<Lesson>,onLesson:(Lesson)->Unit) {
    Spacer(Modifier.height(25.dp));Text(title,fontSize=26.sp,fontWeight=FontWeight.Bold,color=White);Spacer(Modifier.height(14.dp))
    LazyColumn(verticalArrangement=Arrangement.spacedBy(9.dp)){items(items){LessonRow(it){onLesson(it)}}}
}

@Composable
fun ReaderScreen(lesson:Lesson?,tab:String,onBack:()->Unit,onTab:(String)->Unit,onEdit:()->Unit,onToggleBookmark:(Lesson)->Unit,onToggleComplete:(Lesson)->Unit,onNotes:(String)->Unit,onProgress:(Lesson,Int)->Unit,questions:List<QuizQuestion>,question:String,answer:String,onQuestionChange:(String)->Unit,onAnswerChange:(String)->Unit,onAddQuestion:(Lesson)->Unit) {
    if(lesson==null){Text("Lesson not found",color=White);return}
    var localContent by remember(lesson.id,lesson.content){mutableStateOf(lesson.content)}
    var notes by remember(lesson.id,lesson.personalNotes){mutableStateOf(lesson.personalNotes)}
    Spacer(Modifier.height(12.dp))
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
        TextButton(onClick=onBack){Text("‹ Back",color=Purple)}
        Row { IconButton(onClick={onToggleBookmark(lesson)}){Icon(if(lesson.bookmarked)Icons.Default.Bookmark else Icons.Default.BookmarkBorder,null,tint=Purple)};IconButton(onClick=onEdit){Icon(Icons.Default.Edit,null,tint=White)} }
    }
    Text(lesson.title,fontSize=27.sp,fontWeight=FontWeight.Bold,color=White,lineHeight=32.sp)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        listOf("Read","Notes","Quiz").forEach { t -> FilterChip(selected=tab==t,onClick={onTab(t)},label={Text(t)},colors=FilterChipDefaults.filterChipColors(selectedContainerColor=Purple,selectedLabelColor=Bg,containerColor=Panel,labelColor=Muted)) }
        Spacer(Modifier.weight(1f))
        TextButton(onClick={onToggleComplete(lesson)}){Text(if(lesson.completed)"✓ Done" else "Mark done",color=Purple,fontSize=12.sp)}
    }
    when(tab) {
        "Read" -> {
            Text("LESSON CONTENT · Markdown-friendly",fontSize=10.sp,color=Purple,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().heightIn(min=200.dp, max=500.dp).verticalScroll(rememberScrollState()).padding(bottom=16.dp)) {
                Text(localContent.ifBlank{"No lesson content yet. Tap the edit icon to start writing your lesson."},color=White,fontSize=16.sp,lineHeight=26.sp)
                Spacer(Modifier.height(24.dp))
                Text("Reading position: ${lesson.lastPosition}",color=Muted,fontSize=11.sp)
                Slider(value=lesson.lastPosition.toFloat().coerceIn(0f,100f),onValueChange={onProgress(lesson,it.toInt())},valueRange=0f..100f,colors=SliderDefaults.colors(thumbColor=Purple,activeTrackColor=Purple))
            }
        }
        "Notes" -> {
            Text("PERSONAL NOTES",fontSize=10.sp,color=Purple,fontWeight=FontWeight.Bold)
            OutlinedTextField(notes,{notes=it;onNotes(it)},Modifier.fillMaxWidth().heightIn(min=180.dp, max=400.dp),placeholder={Text("Write your own explanations, examples and questions…")})
        }
        "Quiz" -> {
            Text("YOUR REVISION QUESTIONS",fontSize=10.sp,color=Purple,fontWeight=FontWeight.Bold)
            LazyColumn(Modifier.fillMaxWidth().heightIn(max=280.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(questions){q->Card(colors=CardDefaults.cardColors(containerColor=Panel)){Column(Modifier.padding(12.dp)){Text(q.question,color=White,fontWeight=FontWeight.Bold);Text("Answer: ${q.answer}",color=Muted,fontSize=13.sp)}}}}
            OutlinedTextField(question,onQuestionChange,label={Text("Question")},modifier=Modifier.fillMaxWidth())
            OutlinedTextField(answer,onAnswerChange,label={Text("Answer")},modifier=Modifier.fillMaxWidth())
            Button(onClick={onAddQuestion(lesson)},colors=ButtonDefaults.buttonColors(containerColor=Purple,contentColor=Bg),modifier=Modifier.fillMaxWidth()){Text("Add revision question")}
        }
    }
}

@Composable
fun EditorScreen(lesson:Lesson?,onBack:()->Unit,onSave:(Lesson,String,String,String)->Unit) {
    if(lesson==null)return
    var title by remember(lesson.id){mutableStateOf(lesson.title)}
    var content by remember(lesson.id){mutableStateOf(lesson.content)}
    var notes by remember(lesson.id){mutableStateOf(lesson.personalNotes)}
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text("Cancel",color=Muted)};Button(onClick={onSave(lesson,title,content,notes)},colors=ButtonDefaults.buttonColors(containerColor=Purple,contentColor=Bg)){Text("Save lesson")}}
    Text("Lesson editor",fontSize=25.sp,fontWeight=FontWeight.Bold,color=White)
    Text("Use Markdown-style headings and lists for structured notes.",color=Muted,fontSize=12.sp)
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(title,{title=it},Modifier.fillMaxWidth(),label={Text("Lesson title")},singleLine=true)
    Spacer(Modifier.height(9.dp))
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("# Heading","## Subheading","- List","**Bold**","1. Step").forEach { token ->
            AssistChip(onClick={content += if(content.isBlank()) "$token " else "\n$token "},label={Text(token,fontSize=10.sp)},colors=AssistChipDefaults.assistChipColors(containerColor=Panel, labelColor=Purple))
        }
    }
    OutlinedTextField(content,{content=it},Modifier.fillMaxWidth().heightIn(min=250.dp, max=500.dp),label={Text("Lesson content")},placeholder={Text("Write your complete lesson here…")},minLines=10)
    Spacer(Modifier.height(10.dp))
    OutlinedTextField(notes,{notes=it},Modifier.fillMaxWidth(),label={Text("Personal notes")},minLines=2)
    Spacer(Modifier.height(12.dp))
}

@Composable
fun SettingsScreen(dark:Boolean,onDark:(Boolean)->Unit,onExport:()->Unit,onImport:()->Unit) {
    Spacer(Modifier.height(24.dp));Text("Settings",fontSize=27.sp,fontWeight=FontWeight.Bold,color=White)
    Text("Make LEARNBOOK work the way you learn.",color=Muted,fontSize=13.sp)
    Spacer(Modifier.height(18.dp))
    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.DarkMode,null,tint=Purple);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text("Dark appearance",color=White,fontWeight=FontWeight.SemiBold);Text("Premium low-light reading",color=Muted,fontSize=11.sp)};Switch(dark,onDark)}
            HorizontalDivider(color=Panel2)
            Row(Modifier.fillMaxWidth().clickable(onClick=onExport).padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.FileUpload,null,tint=Purple);Spacer(Modifier.width(12.dp));Column{Text("Export backup",color=White);Text("Save your library as a JSON file",color=Muted,fontSize=11.sp)}}
            HorizontalDivider(color=Panel2)
            Row(Modifier.fillMaxWidth().clickable(onClick=onImport).padding(vertical=14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.FileDownload,null,tint=Purple);Spacer(Modifier.width(12.dp));Column{Text("Import backup",color=White);Text("Restore a LEARNBOOK JSON backup",color=Muted,fontSize=11.sp)}}
        }
    }
    Spacer(Modifier.height(18.dp))
    Text("ABOUT",fontSize=10.sp,color=Purple,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
    Spacer(Modifier.height(8.dp))
    Text("LEARNBOOK 1.0.0 · Offline-first personal learning notebook",color=Muted,fontSize=12.sp)
}
