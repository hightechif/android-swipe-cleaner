package com.hightechif.swipecleaner.ui.component

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.hightechif.swipecleaner.R
import com.hightechif.swipecleaner.ui.feature.permission.hasLimitedPhotoAccess
import com.hightechif.swipecleaner.ui.feature.permission.photoPermissions

/** Offers to share more photos while Android gives the app only selected ones. */
@Composable
fun LimitedPhotoAccessComp(onAccessUpdated: () -> Unit) {
    val context = LocalContext.current
    var isLimited by remember { mutableStateOf(hasLimitedPhotoAccess(context)) }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.any { it.value }) onAccessUpdated()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isLimited = hasLimitedPhotoAccess(context)
    }

    if (isLimited) {
        TextButton(onClick = { launcher.launch(photoPermissions) }) {
            Text(text = stringResource(R.string.limited_access_add_photos), color = Color(0xFF6C63FF), fontSize = 13.sp)
        }
    }
}
