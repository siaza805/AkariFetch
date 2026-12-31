package net.akiwave.akarifetch.database.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import net.akiwave.akarifetch.database.DBManager
import net.akiwave.akarifetch.database.dao.CommandTemplateDao
import net.akiwave.akarifetch.database.models.DownloadItem
import net.akiwave.akarifetch.util.extractors.gallerydl.GalleryDlUtil
import net.akiwave.akarifetch.util.extractors.ytdlp.YTDLPUtil
import net.akiwave.akarifetch.work.engine.DownloadEngine


class YTDLPViewModel(private val application: Application) : AndroidViewModel(application) {
    private val dbManager: DBManager
    private val commandTemplateDao: CommandTemplateDao
    private val ytdlpUtil: YTDLPUtil

    init {
        dbManager =  DBManager.getInstance(application)
        commandTemplateDao = DBManager.getInstance(application).commandTemplateDao
        ytdlpUtil = YTDLPUtil(application, commandTemplateDao)
    }

    fun parseYTDLRequestString(item: DownloadItem) : String {
        val engine = DownloadEngine.of(item, ytdlpUtil, GalleryDlUtil(application))
        return engine.describe(engine.buildRequest(item))
    }

    suspend fun getMetadata(item: DownloadItem) : Map<String, String> {
        return ytdlpUtil.getMetadata(item)
    }

    fun getVersion(channel: String) : String {
        return ytdlpUtil.getVersion(application, channel)
    }

    suspend fun getFilenameTemplatePreview(item: DownloadItem, filenameTemplate: String) : String {
        return ytdlpUtil.getFilenameTemplatePreview(item, filenameTemplate)
    }
}