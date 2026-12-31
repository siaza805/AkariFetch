package net.akiwave.akarifetch.database.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import net.akiwave.akarifetch.R
import net.akiwave.akarifetch.database.DBManager
import net.akiwave.akarifetch.database.enums.DownloadType
import net.akiwave.akarifetch.database.models.DownloadItem
import net.akiwave.akarifetch.database.models.Format
import net.akiwave.akarifetch.database.models.ResultItem
import net.akiwave.akarifetch.database.repository.DownloadRepository
import net.akiwave.akarifetch.ui.downloadcard.FormatSelectionBottomSheetDialog.FormatCategory
import net.akiwave.akarifetch.ui.downloadcard.FormatSelectionBottomSheetDialog.FormatSorting
import net.akiwave.akarifetch.ui.downloadcard.FormatTuple
import net.akiwave.akarifetch.ui.downloadcard.MultipleItemFormatTuple
import net.akiwave.akarifetch.util.Extensions.isYoutubeURL
import net.akiwave.akarifetch.util.FileUtil
import net.akiwave.akarifetch.util.FormatUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File

class DownloadCardViewModel(application: Application) : AndroidViewModel(application) {
    var resultItem: ResultItem? = null
        private set

    var downloadItem: DownloadItem? = null
        private set

    fun setDownloadItem(item: DownloadItem?) {
        downloadItem = item
    }

    fun setResultItem(item: ResultItem?) {
        resultItem = item
    }
}