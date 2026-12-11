package com.montazh.app

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.montazh.app.data.Migrate
import com.montazh.app.data.Repo
import com.montazh.app.ui.AppRoot
import com.montazh.app.ui.Nav
import com.montazh.app.ui.Platform
import com.montazh.app.ui.PlatformApi
import java.io.File
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity(), PlatformApi {

    private var ready by mutableStateOf(false)
    private var onContact: ((ContactInfo) -> Unit)? = null
    private var onDocument: ((Uri) -> Unit)? = null
    private var onShot: ((File) -> Unit)? = null
    private var pendingShot: File? = null
    private var onImages: ((List<Uri>) -> Unit)? = null

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Уведомления и контакты одним запросом: система покажет окна по очереди. Только то, что ещё не разрешено. */
    private val askStartup = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private fun askStartupPermissions() {
        val need = buildList {
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_CONTACTS)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (need.isNotEmpty()) askStartup.launch(need.toTypedArray())
    }

    private val askContacts = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) contactPicker.launch(null) else toast(L.t("no_contacts"))
    }

    private val contactPicker = registerForActivityResult(ActivityResultContracts.PickContact()) { uri: Uri? ->
        val cb = onContact
        onContact = null
        if (uri == null || cb == null) return@registerForActivityResult
        val info = readContact(this, uri)
        if (info == null) toast(L.t("no_contacts")) else cb(info)
    }

    private val documentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val cb = onDocument
        onDocument = null
        if (uri != null && cb != null) cb(uri)
    }

    private val camera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = pendingShot
        pendingShot = null
        val cb = onShot
        if (!ok || f == null || cb == null) {
            f?.delete()
            onShot = null
            return@registerForActivityResult
        }
        cb(f)
        launchCamera()
    }

    private val imagesPicker = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        val cb = onImages
        onImages = null
        if (uris.isNotEmpty() && cb != null) cb(uris)
    }

    private fun launchCamera() {
        val f = File(Repo.photoDir, com.montazh.app.data.newId() + ".jpg")
        pendingShot = f
        try {
            camera.launch(fileUri(this, f))
        } catch (e: Exception) {
            pendingShot = null
            onShot = null
            toast(L.t("no_app"))
        }
    }

    /* -------------------------------------------------------- PlatformApi */

    override fun takePhotos(onEach: (File) -> Unit) {
        onShot = onEach
        launchCamera()
    }

    override fun pickImages(onResult: (List<Uri>) -> Unit) {
        onImages = onResult
        try {
            imagesPicker.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        } catch (e: Exception) {
            onImages = null
            toast(L.t("no_app"))
        }
    }

    override fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    private fun startOrToast(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            toast(L.t("no_app"))
        }
    }

    override fun dial(phone: String) {
        startOrToast(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))))
    }

    override fun whatsapp(phone: String) {
        val digits = com.montazh.app.data.Logic.normPhone(phone)
        startOrToast(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
    }

    override fun mail(email: String) {
        startOrToast(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
    }

    override fun waze(address: String) {
        startOrToast(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?q=" + Uri.encode(address) + "&navigate=yes"))
        )
    }

    override fun pickContact(onResult: (ContactInfo) -> Unit) {
        onContact = onResult
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            contactPicker.launch(null)
        } else {
            askContacts.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    override fun pickDocument(onResult: (Uri) -> Unit) {
        onDocument = onResult
        try {
            documentPicker.launch(arrayOf("application/pdf", "image/*"))
        } catch (e: Exception) {
            onDocument = null
            toast(L.t("no_app"))
        }
    }

    override fun pickDate(initial: String, onSet: (String) -> Unit) {
        val cal = Calendar.getInstance()
        val d = initial.split("-")
        if (d.size == 3) {
            d[0].toIntOrNull()?.let { cal.set(Calendar.YEAR, it) }
            d[1].toIntOrNull()?.let { cal.set(Calendar.MONTH, it - 1) }
            d[2].toIntOrNull()?.let { cal.set(Calendar.DAY_OF_MONTH, it) }
        }
        DatePickerDialog(
            this,
            { _, y, m, day -> onSet(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, day)) },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    override fun pickTime(initial: String, onSet: (String) -> Unit) {
        val t = initial.split(":")
        TimePickerDialog(
            this,
            { _, h, m -> onSet(String.format(Locale.US, "%02d:%02d", h, m)) },
            t.getOrNull(0)?.toIntOrNull() ?: 9, t.getOrNull(1)?.toIntOrNull() ?: 0, true,
        ).show()
    }

    override fun openFile(file: File, mime: String) {
        if (!com.montazh.app.openFile(this, file, mime)) toast(L.t("no_app"))
    }

    override fun fileName(uri: Uri, fallback: String): String = fileNameFromUri(this, uri, fallback)

    override fun mimeOf(uri: Uri): String = contentResolver.getType(uri) ?: "application/pdf"

    override fun copyIn(uri: Uri, target: File): Boolean = copyToFile(this, uri, target)

    override fun remind(key: String, title: String, body: String, date: String, time: String) {
        scheduleReminder(this, key, title, body, date, time)
    }

    override fun prefs(): android.content.SharedPreferences =
        getSharedPreferences("montazh", MODE_PRIVATE)

    /* --------------------------------------------------------------- жизнь */

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        L.load(this)
        Repo.init(this)
        Platform.api = this
        ensureChannel(this)

        setContent {
            MontazhTheme {
                LaunchedEffect(Unit) {
                    Migrate.run(this@MainActivity)
                    ready = true
                    // Дочистить файлы и напоминания, если прошлое удаление прервалось.
                    com.montazh.app.data.Cleanup.protectedPhotos = { com.montazh.app.ui.Drafts.allPhotoFiles() }
                    com.montazh.app.data.Cleanup.cancelReminder = { id -> scheduleReminder(applicationContext, "meet:$id", "", "", "", "") }
                    try {
                        com.montazh.app.data.Cleanup.run()
                    } catch (e: Exception) {
                        // Повторим при следующем запуске.
                    }
                    // Разрешения — через секунду после того, как экран показался, по очереди.
                    kotlinx.coroutines.delay(1000)
                    askStartupPermissions()
                }
                val dir = if (L.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .imePadding()
                    ) {
                        if (ready) {
                            BackHandler { if (!Nav.back()) finish() }
                            AppRoot { code -> L.set(this@MainActivity, code) }
                        }
                    }
                }
            }
        }
    }
}
