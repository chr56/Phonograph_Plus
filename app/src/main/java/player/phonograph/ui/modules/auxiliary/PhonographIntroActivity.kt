/*
 *  Copyright (c) 2022~2026 chr_56
 */

package player.phonograph.ui.modules.auxiliary

import lib.storage.launcher.OpenDocumentContract
import player.phonograph.R
import player.phonograph.foundation.permission.PermissionDetail
import player.phonograph.foundation.permission.hasPermission
import player.phonograph.foundation.permission.necessaryPermissions
import player.phonograph.mechanism.backup.Backup
import player.phonograph.settings.Keys
import player.phonograph.settings.PrerequisiteSettings
import player.phonograph.settings.Settings
import player.phonograph.ui.basis.ComposeActivity
import player.phonograph.ui.modules.backup.BackupImportDialog
import player.phonograph.ui.modules.main.MainActivity
import player.phonograph.ui.resource.Texts
import util.theme.materials.MaterialColor
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Done
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.lifecycleScope
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileInputStream

// todo: use a standalone package for Intro, and split into files
class PhonographIntroActivity : ComposeActivity() {

    private var isFirstRun: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        isFirstRun = intent.getBooleanExtra(EXTRA_IS_FIRST_INTRO, false)

        // do not use `SystemBarsControllerDelegate`, it relies on Settings; todo: make SystemBarsControllerDelegate setting-free
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        setContent {
            IntroContent(
                onCancelled = ::onIntroCancelled,
                onFinished = ::onIntroFinished,
                importBackups = ::importBackups,
                onSystemBarIconChange = ::updateSystemBarIcon,
            )
        }
    }

    private fun updateSystemBarIcon(useDarkIcons: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = useDarkIcons
            isAppearanceLightNavigationBars = useDarkIcons
        }
    }

    private fun onIntroCancelled() {
        if (isFirstRun) PrerequisiteSettings.instance(this).introShown = false
        finish()
    }

    private fun onIntroFinished() {
        if (!isFirstRun) {
            finish()
            return
        }
        startActivity(
            MainActivity.launchingIntent(
                this, Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        )
        PrerequisiteSettings.instance(this).introShown = true
        finish()
    }

    private fun importBackups(uri: Uri?) {
        if (uri == null) return
        lifecycleScope.launch(Dispatchers.IO) {
            importBackupArchive(this@PhonographIntroActivity, uri)
        }
    }

    private suspend fun importBackupArchive(context: Context, uri: Uri) {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            FileInputStream(descriptor.fileDescriptor).use { stream ->
                val sessionId = Backup.Import.startImportBackupFromArchive(context, stream)
                withContext(Dispatchers.Main) {
                    BackupImportDialog.newInstance(sessionId).show(supportFragmentManager, "IMPORT")
                }
            }
        }
    }

    companion object {
        private const val EXTRA_IS_FIRST_INTRO = "is_first_intro"

        fun launchingIntent(context: Context, isFirstIntro: Boolean): Intent =
            Intent(context, PhonographIntroActivity::class.java).apply {
                putExtra(EXTRA_IS_FIRST_INTRO, isFirstIntro)
            }
    }

}

@Composable
private fun IntroContent(
    onCancelled: () -> Unit,
    onFinished: () -> Unit,
    importBackups: (Uri?) -> Unit,
    onSystemBarIconChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current

    val settingState = remember { SettingState() }

    val permissionState = remember { PermissionSlideState(necessaryPermissions) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionState.refresh(context) }

    val importBackupLauncher =
        rememberLauncherForActivityResult(OpenDocumentContract(), importBackups)

    IntroWizard(
        slides = listOf(
            IntroSlide(
                backgroundColorRes = MaterialColor.Blue._900.asResource,
            ) {
                SimpleIntroSlide(
                    titleRes = R.string.app_name,
                    descriptionRes = R.string.tips_welcome_to_phonograph,
                    imageRes = R.drawable.icon_web,
                )
            },
            IntroSlide(
                backgroundColorRes = MaterialColor.Yellow._900.asResource,
                policy = IntroSlidePolicy(
                    isRespected = { permissionState.allRequiredGranted },
                    onRejected = {
                        Toast.makeText(context, R.string.err_permissions_denied, Toast.LENGTH_SHORT).show()
                    },
                ),
            ) {
                PermissionSlide(permissionState)
            },
            IntroSlide(
                backgroundColorRes = MaterialColor.DeepPurple._800.asResource,
                policy = IntroSlidePolicy(
                    isRespected = { settingState.choice != null },
                    onRejected = {
                        Toast.makeText(context, R.string.tips_choose_at_least_one, Toast.LENGTH_SHORT).show()
                    },
                ),
            ) {
                SettingSlide(settingState) {
                    importBackupLauncher.launch(OpenDocumentContract.Config(arrayOf("*/*")))
                }
            },
            IntroSlide(
                backgroundColorRes = MaterialColor.Green._800.asResource,
            ) {
                SimpleIntroSlide(
                    descriptionRes = R.string.state_completed,
                    imageRes = R.drawable.icon_web,
                )
            },
        ),
        onCancelled = onCancelled,
        onFinished = onFinished,
        onSystemBarIconChange = onSystemBarIconChange,
    )
}

@Stable
private class IntroSlidePolicy(
    val isRespected: () -> Boolean,
    val onRejected: () -> Unit,
)

private class IntroSlide(
    @ColorRes val backgroundColorRes: Int,
    val policy: IntroSlidePolicy? = null,
    val content: @Composable () -> Unit,
)

@Stable
private class IntroPageState(
    val pagerState: PagerState,
    private val scope: CoroutineScope,
    private val slides: State<List<IntroSlide>>,
    private val onCancelled: State<() -> Unit>,
    private val onFinished: State<() -> Unit>,
) {
    val currentPage: Int get() = pagerState.currentPage
    val lastPage: Int get() = slides.value.lastIndex

    private var lastAllowedPage = pagerState.currentPage

    fun previous() = gotoPage(currentPage - 1)

    fun next() {
        val page = currentPage
        if (canLeave(page)) gotoPage(page + 1) else rejectLeaving(page)
    }

    fun back() {
        if (currentPage > 0) previous() else onCancelled.value()
    }

    fun done() {
        val page = currentPage
        if (canLeave(page)) onFinished.value() else rejectLeaving(page)
    }

    suspend fun observeSwipes() {
        // guard swiping forward from a slide whose policy is not respected
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if ((page > lastAllowedPage) && !canLeave(lastAllowedPage)) {
                pagerState.animateScrollToPage(lastAllowedPage)
            } else {
                lastAllowedPage = page
            }
        }
    }

    private fun gotoPage(page: Int) {
        scope.launch { pagerState.animateScrollToPage(page.coerceIn(0, lastPage)) }
    }

    private fun canLeave(page: Int): Boolean = slides.value.getOrNull(page)?.policy?.isRespected?.invoke() ?: true
    private fun rejectLeaving(page: Int) = slides.value.getOrNull(page)?.policy?.onRejected?.invoke() ?: Unit
}

@Composable
private fun rememberIntroPageState(
    slides: List<IntroSlide>,
    onCancelled: () -> Unit,
    onFinished: () -> Unit,
): IntroPageState {
    val currentSlides = rememberUpdatedState(slides)
    val currentOnCancelled = rememberUpdatedState(onCancelled)
    val currentOnFinished = rememberUpdatedState(onFinished)
    val pagerState = rememberPagerState { slides.size }
    val scope = rememberCoroutineScope()
    val state = remember(pagerState, scope) {
        IntroPageState(pagerState, scope, currentSlides, currentOnCancelled, currentOnFinished)
    }
    LaunchedEffect(state) { state.observeSwipes() }
    return state
}

@Composable
private fun IntroWizard(
    slides: List<IntroSlide>,
    onCancelled: () -> Unit,
    onFinished: () -> Unit,
    onSystemBarIconChange: (Boolean) -> Unit,
) {
    if (slides.isEmpty()) return

    val state = rememberIntroPageState(slides, onCancelled, onFinished)
    val colors = slides.map { colorResource(it.backgroundColorRes) }
    val backgroundColor = slideBackgroundColor(colors, state.pagerState)
    val useDarkIcons = backgroundColor.prefersDarkSystemBarIcons()
    val insets = WindowInsets.systemBars.union(WindowInsets.displayCutout)

    LaunchedEffect(useDarkIcons) { onSystemBarIconChange(useDarkIcons) }

    BackHandler(onBack = state::back)

    IntroPaintedBackground(colors, state.pagerState) {
        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = state.pagerState,
                modifier = Modifier
                    .weight(1f)
                    .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            ) { page ->
                slides[page].content()
            }

            IntroNavigationBar(
                currentPage = state.currentPage,
                lastPage = state.lastPage,
                modifier = Modifier.windowInsetsPadding(
                    insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
                onPrevious = state::previous,
                onNext = state::next,
                onDone = state::done,
            )
        }
    }
}

@Composable
private fun IntroPaintedBackground(
    colors: List<Color>,
    pagerState: PagerState,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(slideBackgroundColor(colors, pagerState)),
    ) {
        content()
    }
}

private fun slideBackgroundColor(colors: List<Color>, pagerState: PagerState): Color {
    val lastIndex = colors.lastIndex
    if (lastIndex < 0) return Color.Black
    if (lastIndex == 0) return colors[0]
    val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
    val from = floor(position).toInt().coerceIn(0, lastIndex)
    val to = ceil(position).toInt().coerceIn(0, lastIndex)
    return lerp(colors[from], colors[to], (position - from).coerceIn(0f, 1f))
}

private fun Color.prefersDarkSystemBarIcons(): Boolean {
    val backgroundLuminance = luminance()
    val whiteContrast = 1.05f / (backgroundLuminance + 0.05f)
    val blackContrast = (backgroundLuminance + 0.05f) / 0.05f
    return blackContrast > whiteContrast
}

@Composable
private fun IntroNavigationBar(
    currentPage: Int,
    lastPage: Int,
    modifier: Modifier = Modifier,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit,
) {
    val lastSlide = currentPage == lastPage
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (currentPage > 0) {
            IntroNavigationButton(
                icon = Icons.AutoMirrored.Default.ArrowBack,
                description = stringResource(R.string.action_previous),
                onClick = onPrevious,
            )
        } else {
            Spacer(Modifier.size(48.dp))
        }
        IntroIndicator(currentPage, lastPage + 1, Modifier.weight(1f))
        IntroNavigationButton(
            icon = if (lastSlide) Icons.Default.Done else Icons.AutoMirrored.Default.ArrowForward,
            description = stringResource(if (lastSlide) android.R.string.ok else R.string.action_next),
            onClick = if (lastSlide) onDone else onNext,
        )
    }
}

@Composable
private fun IntroNavigationButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, description, tint = Color.White)
    }
}

@Composable
private fun IntroIndicator(selected: Int, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .padding(horizontal = 4.dp)
                    .size(8.dp)
                    .background(
                        color = if (index == selected) Color.White else Color.White.copy(alpha = 0.4f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun IntroSlideFrame(
    @StringRes titleRes: Int,
    @StringRes descriptionRes: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 32.dp, top = 48.dp, end = 24.dp, bottom = 16.dp),
    ) {
        if (titleRes != 0) Text(
            text = stringResource(titleRes),
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
        if (descriptionRes != 0) Text(
            text = stringResource(descriptionRes),
            modifier = Modifier.padding(top = 8.dp),
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.7f),
        )
        Column(Modifier.padding(top = 16.dp), content = content)
    }
}

@Composable
private fun SimpleIntroSlide(
    @StringRes descriptionRes: Int,
    @DrawableRes imageRes: Int,
    @StringRes titleRes: Int = 0,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val minHeight = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (titleRes != 0) Text(
                text = stringResource(titleRes),
                modifier = Modifier.fillMaxWidth(),
                fontSize = 28.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Image(
                painter = painterResource(imageRes),
                contentDescription = null,
                modifier = Modifier
                    .padding(top = 32.dp)
                    .size(160.dp),
            )
            Text(
                text = stringResource(descriptionRes),
                modifier = Modifier
                    .padding(top = 32.dp)
                    .fillMaxWidth(),
                fontSize = 16.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Stable
private class PermissionSlideState(val details: List<PermissionDetail>) {

    val permissions: Array<String> get() = details.map { it.permission }.toTypedArray()

    val allRequiredGranted: Boolean get() = details.all { !it.required || isGranted(it.permission) }

    private val grantedPermissions = mutableStateMapOf<String, Boolean>()

    fun isGranted(permission: String): Boolean = grantedPermissions[permission] == true

    fun refresh(context: Context) {
        for (detail in details) {
            grantedPermissions[detail.permission] = hasPermission(context, detail.permission)
        }
    }
}

@Composable
private fun PermissionSlide(state: PermissionSlideState) {
    val context = LocalContext.current
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        state.refresh(context)
    }
    val requestAllPermissions =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            state.refresh(context)
        }

    IntroSlideFrame(
        titleRes = R.string.action_grant_permission,
        descriptionRes = R.string.tips_grant_permission_description,
    ) {
        for (detail in state.details) {
            PermissionItem(
                detail = detail,
                granted = state.isGranted(detail.permission),
                onClick = { requestPermission.launch(detail.permission) },
            )
        }
        Text(
            text = stringResource(R.string.action_grant_all),
            modifier = Modifier
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .clickable { requestAllPermissions.launch(state.permissions) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color.White,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun PermissionItem(detail: PermissionDetail, granted: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(
                if (granted) Color(MaterialColor.Green._600.asColor) else Color(MaterialColor.Red._600.asColor)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = Texts.permissionName(context, detail.permission).toString(),
            fontSize = 15.sp,
            color = Color.White,
        )
        val description = Texts.permissionDescription(context, detail.permission)
        if (description != null) Text(
            text = description.toString(),
            modifier = Modifier.padding(top = 2.dp),
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.8f),
        )
    }
}

/**
 * The only place that allows explicit initialization of Datastore Setting
 */
@Stable
private class SettingState {

    var choice: Boolean? by mutableStateOf(null)
        private set

    fun choose(context: Context, value: Boolean) {
        choice = value
        Settings(context)[Keys.checkUpgradeAtStartup].data = value
    }
}

@Composable
private fun SettingSlide(state: SettingState, onImportBackup: () -> Unit) {
    val context = LocalContext.current
    IntroSlideFrame(titleRes = R.string.action_settings, descriptionRes = 0) {
        Text(
            text = stringResource(R.string.action_check_for_updates),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
        Text(
            text = stringResource(R.string.pref_summary_auto_check_for_updates) +
                    "\n\n" +
                    stringResource(R.string.pref_summary_auto_check_for_updates_extra_description),
            modifier = Modifier.padding(top = 8.dp),
            fontSize = 12.sp,
            color = Color.White.copy(alpha = 0.7f),
        )
        ChoiceItem(R.string.pref_title_auto_check_for_updates, state.choice == true) { state.choose(context, true) }
        ChoiceItem(R.string.disable, state.choice == false) { state.choose(context, false) }

        Text(
            text = stringResource(R.string.label_backup),
            modifier = Modifier.padding(top = 24.dp),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White,
        )
        Text(
            text = stringResource(R.string.action_import, stringResource(R.string.label_backup)),
            modifier = Modifier
                .padding(top = 12.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .clickable(onClick = onImportBackup)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color.White,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun ChoiceItem(@StringRes textRes: Int, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onSelect,
            colors = RadioButtonDefaults.colors(
                selectedColor = Color.White,
                unselectedColor = Color.White.copy(alpha = 0.6f),
            ),
        )
        Text(
            text = stringResource(textRes),
            modifier = Modifier.padding(start = 8.dp),
            color = Color.White,
            fontSize = 16.sp,
        )
    }
}