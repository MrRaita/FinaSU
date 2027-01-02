package me.weishu.kernelsu.ui.screen.appprofile

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.model.SuiMode
import me.weishu.kernelsu.ui.screen.sui.labelRes

enum class Mode(@field:StringRes private val res: Int) {
    Default(R.string.profile_default),
    Template(R.string.profile_template),
    Custom(R.string.profile_custom);

    val text: String
        @Composable get() = stringResource(res)
}

/** Names the permission an app holds, so it can be read without opening the tab. */
@Composable
internal fun suiTabLabel(mode: SuiMode): String {
    val title = stringResource(R.string.sui_title)
    return when (mode) {
        SuiMode.ROOT -> "$title · root"
        SuiMode.SHELL -> "$title · shell"
        SuiMode.DENY -> "$title · ${stringResource(mode.labelRes)}"
        SuiMode.DEFAULT, SuiMode.HIDDEN -> title
    }
}
