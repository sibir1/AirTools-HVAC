package com.montazh.app

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.provider.CalendarContract
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.content.ActivityNotFoundException
import android.content.Intent
import java.io.File
import java.util.Calendar

sealed interface Nav {
    data object Home : Nav
    data object NewProject : Nav
    data class Proj(val id: String, val tab: Int = 0) : Nav
    data class EditProj(val id: String) : Nav
    data class WorkView(val pid: String, val wid: String) : Nav
    data class VisitView(val pid: String, val vid: String) : Nav
    data object CalendarView : Nav
    data class PhotosView(val pid: String, val oid: String, val visit: Boolean) : Nav
}

class MainActivity : ComponentActivity() {

    private var nav by mutableStateOf<Nav>(Nav.Home)
    private var menuOpen by mutableStateOf(false)
    private var photoTag = 0
    private var pendingPhoto: File? = null

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val askContacts = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pickContact.launch(null) else toast(L.t("no_contacts"))
    }

    private val pickContact = registerForActivityResult(ActivityResultContracts.PickContact()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        val info = readContact(this, uri)
        if (info == null) {
            toast(L.t("no_contacts"))
            return@registerForActivityResult
        }
        if (info.first.isNotBlank()) NewForm.fn = info.first
        if (info.last.isNotBlank()) NewForm.ln = info.last
        if (info.phone.isNotBlank()) NewForm.phone = info.phone
        if (info.city.isNotBlank()) NewForm.city = info.city
        if (info.street.isNotBlank()) NewForm.addr = info.street
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingPhoto
        pendingPhoto = null
        if (!ok || f == null) {
            f?.delete()
            return@registerForActivityResult
        }
        val tag = photoTag
        Busy.start(L.t("loading_photo"))
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { shrinkInPlace(f) }
            addPhoto(f.name, tag)
            Busy.stop()
        }
    }

    private val pickPhotos = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        val tag = photoTag
        Busy.start(L.t("loading_photo"))
        lifecycleScope.launch {
            val names = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val f = File(Store.photoDir, "${newId()}.jpg")
                    if (copyToFile(this@MainActivity, uri, f)) {
                        shrinkInPlace(f)
                        f.name
                    } else {
                        null
                    }
                }
            }
            names.forEach { addPhoto(it, tag) }
            Busy.stop()
        }
    }

    private val pickPdf = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val pid = when (val state = nav) {
            is Nav.Proj -> state.id
            is Nav.WorkView -> state.pid
            is Nav.VisitView -> state.pid
            else -> null
        }
        val p = Store.project(pid)
        if (p == null) {
            toast(L.t("file_error"))
            return@registerForActivityResult
        }
        Busy.start(L.t("loading_file"))
        lifecycleScope.launch {
            val name = withContext(Dispatchers.IO) { fileNameFromUri(this@MainActivity, uri, "drawing.pdf") }
            val f = File(Store.docDir, "${newId()}.pdf")
            val ok = withContext(Dispatchers.IO) { copyToFile(this@MainActivity, uri, f) }
            if (ok) {
                p.draws.add(Draw(name = name, file = f.name))
                Store.log(p, "${L.t("ev_drawing")}: $name")
                Store.save()
            } else {
                f.delete()
                toast(L.t("file_error"))
            }
            Busy.stop()
        }
    }

    private fun addPhoto(fileName: String, tag: Int) {
        val state = nav as? Nav.PhotosView ?: return
        val p = Store.project(state.pid) ?: return
        val list = if (state.visit) Store.visit(p, state.oid)?.ph else Store.work(p, state.oid)?.ph
        if (list == null) return
        list.add(Photo(file = fileName, tg = tag))
        val owner = if (state.visit) visitKind(Store.visit(p, state.oid)?.kind ?: 0)
        else Store.work(p, state.oid)?.n.orEmpty()
        Store.log(p, "$owner: ${L.t("ev_photo")} (${tagName(tag)})")
        Store.save()
    }

    private fun openUri(uri: Uri, missing: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            toast(missing)
        } catch (e: Exception) {
            toast(missing)
        }
    }

    private fun digits(phone: String): String = phone.filter { it.isDigit() }

    private fun dial(p: Project) {
        if (p.phone.isBlank()) {
            toast(L.t("no_phone")); editProject(p.id); return
        }
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(p.phone))))
        } catch (e: Exception) {
            toast(L.t("no_app"))
        }
    }

    private fun whatsapp(p: Project) {
        if (p.phone.isBlank()) {
            toast(L.t("no_phone")); editProject(p.id); return
        }
        openUri(Uri.parse("https://wa.me/" + digits(p.phone)), L.t("no_app"))
    }

    private fun mail(p: Project) {
        if (p.email.isBlank()) {
            toast(L.t("no_email")); editProject(p.id); return
        }
        try {
            startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + p.email)))
        } catch (e: Exception) {
            toast(L.t("no_app"))
        }
    }

    private fun waze(p: Project) {
        val address = p.place
        if (address.isBlank()) {
            toast(L.t("no_address")); editProject(p.id); return
        }
        openUri(Uri.parse("https://waze.com/ul?q=" + Uri.encode(address) + "&navigate=yes"), L.t("no_app"))
    }

    private fun editProject(id: String) {
        Store.project(id)?.let { NewForm.from(it) }
        nav = Nav.EditProj(id)
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun showDatePicker(initial: String, onSet: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val parts = initial.split("-")
        if (parts.size == 3) {
            parts[0].toIntOrNull()?.let { cal.set(Calendar.YEAR, it) }
            parts[1].toIntOrNull()?.let { cal.set(Calendar.MONTH, it - 1) }
            parts[2].toIntOrNull()?.let { cal.set(Calendar.DAY_OF_MONTH, it) }
        }
        DatePickerDialog(
            this,
            { _, y, m, d -> onSet(String.format("%04d-%02d-%02d", y, m + 1, d)) },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    private fun showTimePicker(initial: String, onSet: (String) -> Unit) {
        val parts = initial.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        TimePickerDialog(
            this,
            { _, hh, mm -> onSet(String.format("%02d:%02d", hh, mm)) },
            h, m, true,
        ).show()
    }

    private fun toPhoneCalendar(p: Project, v: Visit) {
        if (v.date.isBlank()) return
        val parts = v.date.split("-")
        if (parts.size != 3) return
        val t = v.time.split(":")
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parts[0].toIntOrNull() ?: return)
            set(Calendar.MONTH, (parts[1].toIntOrNull() ?: return) - 1)
            set(Calendar.DAY_OF_MONTH, parts[2].toIntOrNull() ?: return)
            set(Calendar.HOUR_OF_DAY, t.getOrNull(0)?.toIntOrNull() ?: 9)
            set(Calendar.MINUTE, t.getOrNull(1)?.toIntOrNull() ?: 0)
            set(Calendar.SECOND, 0)
        }
        try {
            startActivity(
                Intent(Intent.ACTION_INSERT)
                    .setData(CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, cal.timeInMillis + 2 * 60 * 60 * 1000)
                    .putExtra(CalendarContract.Events.TITLE, visitKind(v.kind) + " — " + p.title)
                    .putExtra(CalendarContract.Events.EVENT_LOCATION, p.place)
                    .putExtra(CalendarContract.Events.DESCRIPTION, v.note)
            )
        } catch (e: Exception) {
            toast(L.t("no_app"))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        L.load(this)
        Store.init(this)
        ensureChannel(this)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MontazhTheme {
                val dir = if (L.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .imePadding()
                    ) {
                        AppContent()
                    }
                    if (Busy.on) BusyOverlay()
                    if (menuOpen) {
                        LanguageMenu(
                            onClose = { menuOpen = false },
                            onCalendar = { menuOpen = false; nav = Nav.CalendarView },
                        ) { code ->
                            L.set(this@MainActivity, code)
                            menuOpen = false
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun AppContent() {
        val actions = Actions(
            back = { goBack() },
            openMenu = { menuOpen = true },
            openProject = { nav = Nav.Proj(it) },
            openWork = { pid, wid -> nav = Nav.WorkView(pid, wid) },
            openPhotos = { pid, oid, isVisit -> nav = Nav.PhotosView(pid, oid, isVisit) },
            openVisit = { pid, vid -> nav = Nav.VisitView(pid, vid) },
            openCalendar = { nav = Nav.CalendarView },
            pickTime = { initial, onSet -> showTimePicker(initial, onSet) },
            toPhoneCalendar = { p, v -> toPhoneCalendar(p, v) },
            newProject = { NewForm.clear(); nav = Nav.NewProject },
            pickContact = {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    pickContact.launch(null)
                } else {
                    askContacts.launch(Manifest.permission.READ_CONTACTS)
                }
            },
            takePhoto = { tag ->
                photoTag = tag
                val f = File(Store.photoDir, "${newId()}.jpg")
                pendingPhoto = f
                try {
                    takePhoto.launch(fileUri(this, f))
                } catch (e: Exception) {
                    pendingPhoto = null
                    toast(L.t("camera"))
                }
            },
            pickPhotos = { tag ->
                photoTag = tag
                pickPhotos.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            pickPdf = {
                try {
                    pickPdf.launch(arrayOf("application/pdf"))
                } catch (e: Exception) {
                    toast(L.t("no_pdf_app"))
                }
            },
            openDoc = { d ->
                if (!openPdf(this, Store.docFile(d))) toast(L.t("no_pdf_app"))
            },
            pickDate = { initial, onSet -> showDatePicker(initial, onSet) },
            editProject = { editProject(it) },
            dial = { dial(it) },
            whatsapp = { whatsapp(it) },
            mail = { mail(it) },
            waze = { waze(it) },
            toast = { toast(it) },
            dueChanged = { p, w -> syncDue(this, p, w) },
        )

        val rev = Store.rev

        BackHandler(enabled = nav != Nav.Home || menuOpen) {
            if (menuOpen) menuOpen = false else goBack()
        }

        when (val state = nav) {
            Nav.Home -> HomeScreen(rev, actions)

            Nav.NewProject -> NewProjectScreen(actions) { p -> nav = Nav.Proj(p.id) }

            is Nav.Proj -> {
                val p = Store.project(state.id)
                if (p == null) nav = Nav.Home
                else ProjectScreen(p, rev, state.tab, { nav = Nav.Proj(state.id, it) }, actions)
            }

            is Nav.EditProj -> {
                val p = Store.project(state.id)
                if (p == null) nav = Nav.Home else EditProjectScreen(p, actions)
            }

            is Nav.WorkView -> {
                val p = Store.project(state.pid)
                val w = Store.work(p, state.wid)
                if (p == null || w == null) nav = Nav.Home else WorkScreen(p, w, rev, actions)
            }

            Nav.CalendarView -> CalendarScreen(rev, actions)

            is Nav.VisitView -> {
                val p = Store.project(state.pid)
                val v = Store.visit(p, state.vid)
                if (p == null || v == null) nav = Nav.Home else VisitScreen(p, v, rev, actions)
            }

            is Nav.PhotosView -> {
                val p = Store.project(state.pid)
                val list = if (state.visit) Store.visit(p, state.oid)?.ph else Store.work(p, state.oid)?.ph
                val owner = if (state.visit) visitKind(Store.visit(p, state.oid)?.kind ?: 0)
                else Store.work(p, state.oid)?.n.orEmpty()
                if (p == null || list == null) nav = Nav.Home
                else PhotosScreen(p, owner, list, rev, actions)
            }
        }
    }

    private fun goBack() {
        nav = when (val state = nav) {
            is Nav.PhotosView ->
                if (state.visit) Nav.VisitView(state.pid, state.oid) else Nav.WorkView(state.pid, state.oid)
            is Nav.VisitView -> Nav.Proj(state.pid)
            Nav.CalendarView -> Nav.Home
            is Nav.WorkView -> Nav.Proj(state.pid)
            is Nav.Proj -> Nav.Home
            is Nav.EditProj -> Nav.Proj(state.id)
            Nav.NewProject -> Nav.Home
            Nav.Home -> {
                finish()
                Nav.Home
            }
        }
    }
}
