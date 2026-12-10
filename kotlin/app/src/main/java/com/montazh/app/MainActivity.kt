package com.montazh.app

import android.Manifest
import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Calendar

sealed interface Nav {
    data object Home : Nav
    data object NewProject : Nav
    data class Proj(val id: String, val tab: Int = 0) : Nav
    data class WorkView(val pid: String, val wid: String) : Nav
    data class PhotosView(val pid: String, val wid: String) : Nav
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
        shrinkInPlace(f)
        addPhoto(f.name, photoTag)
    }

    private val pickPhotos = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(12)
    ) { uris ->
        if (uris.isEmpty()) return@registerForActivityResult
        uris.forEach { uri ->
            val f = File(Store.photoDir, "${newId()}.jpg")
            if (copyToFile(this, uri, f)) {
                shrinkInPlace(f)
                addPhoto(f.name, photoTag)
            }
        }
    }

    private val pickPdf = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        val state = nav
        val pid = when (state) {
            is Nav.Proj -> state.id
            is Nav.WorkView -> state.pid
            else -> null
        } ?: return@registerForActivityResult
        val p = Store.project(pid) ?: return@registerForActivityResult
        val name = fileNameFromUri(this, uri, "drawing.pdf")
        val f = File(Store.docDir, "${newId()}.pdf")
        if (copyToFile(this, uri, f)) {
            p.draws.add(Draw(name = name, file = f.name))
            Store.log(p, "${L.t("ev_drawing")}: $name")
            Store.save()
        }
    }

    private fun addPhoto(fileName: String, tag: Int) {
        val state = nav
        val ids = when (state) {
            is Nav.PhotosView -> state.pid to state.wid
            is Nav.WorkView -> state.pid to state.wid
            else -> null
        } ?: return
        val p = Store.project(ids.first) ?: return
        val w = Store.work(p, ids.second) ?: return
        w.ph.add(Photo(file = fileName, tg = tag))
        Store.log(p, "${w.n}: ${L.t("ev_photo")} (${tagName(tag)})")
        Store.save()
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
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                        AppContent()
                    }
                    if (menuOpen) {
                        LanguageMenu(onClose = { menuOpen = false }) { code ->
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
            openPhotos = { pid, wid -> nav = Nav.PhotosView(pid, wid) },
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
            toast = { toast(it) },
            dueChanged = { p, w -> syncDue(this, p, w) },
        )

        BackHandler(enabled = nav != Nav.Home || menuOpen) {
            if (menuOpen) menuOpen = false else goBack()
        }

        when (val state = nav) {
            Nav.Home -> HomeScreen(actions)

            Nav.NewProject -> NewProjectScreen(actions) { p -> nav = Nav.Proj(p.id) }

            is Nav.Proj -> {
                val p = Store.project(state.id)
                if (p == null) nav = Nav.Home
                else ProjectScreen(p, state.tab, { nav = Nav.Proj(state.id, it) }, actions)
            }

            is Nav.WorkView -> {
                val p = Store.project(state.pid)
                val w = Store.work(p, state.wid)
                if (p == null || w == null) nav = Nav.Home else WorkScreen(p, w, actions)
            }

            is Nav.PhotosView -> {
                val p = Store.project(state.pid)
                val w = Store.work(p, state.wid)
                if (p == null || w == null) nav = Nav.Home else PhotosScreen(p, w, actions)
            }
        }
    }

    private fun goBack() {
        nav = when (val state = nav) {
            is Nav.PhotosView -> Nav.WorkView(state.pid, state.wid)
            is Nav.WorkView -> Nav.Proj(state.pid)
            is Nav.Proj -> Nav.Home
            Nav.NewProject -> Nav.Home
            Nav.Home -> {
                finish()
                Nav.Home
            }
        }
    }
}
