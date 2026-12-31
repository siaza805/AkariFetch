package net.akiwave.akarifetch.database.repository

import net.akiwave.akarifetch.database.DBManager
import net.akiwave.akarifetch.database.dao.CommandTemplateDao
import net.akiwave.akarifetch.database.enums.Engine
import net.akiwave.akarifetch.database.models.CommandTemplate
import net.akiwave.akarifetch.database.models.TemplateShortcut
import kotlinx.coroutines.flow.Flow

class CommandTemplateRepository(private val commandDao: CommandTemplateDao) {
    val items : Flow<List<CommandTemplate>> = commandDao.getAllTemplatesFlow()
    val shortcuts : Flow<List<TemplateShortcut>> = commandDao.getAllShortcutsFlow()

    enum class CommandTemplateSortType {
        DATE, TITLE, LENGTH
    }

    fun getAll() : List<CommandTemplate> {
        return commandDao.getAllTemplates()
    }

    fun getFiltered(query : String, sortType: CommandTemplateSortType, sort: DBManager.SORTING) : List<CommandTemplate> {
        return when(sortType){
            CommandTemplateSortType.DATE ->  commandDao.getCommandsSortedByID(query,  sort.toString())
            CommandTemplateSortType.TITLE ->  commandDao.getCommandsSortedByTitle(query,  sort.toString())
            CommandTemplateSortType.LENGTH ->  commandDao.getCommandsSortedByContentLength(query,  sort.toString())
        }
    }

    fun getTotalNumber(engine: Engine = Engine.ytdlp) : Int {
        return commandDao.getTotalNumber(engine)
    }

    fun getAllFor(engine: Engine) : List<CommandTemplate> {
        return commandDao.getAllTemplatesFor(engine)
    }

    fun getTotalShortcutNumber() : Int {
        return commandDao.getTotalShortcutNumber()
    }

    fun getItem(id: Long) : CommandTemplate {
        return commandDao.getTemplate(id)!!
    }

    suspend fun insert(item: CommandTemplate){
        commandDao.insert(item)
    }

    suspend fun delete(item: CommandTemplate){
        commandDao.delete(item.id)
    }

    fun getAllShortCuts() : List<TemplateShortcut> {
        return commandDao.getAllShortcuts()
    }

    suspend fun insertShortcut(item: TemplateShortcut){
        if (commandDao.checkExistingShortcut(item.content) == 0){
            commandDao.insertShortcut(item)
        }
    }

    suspend fun deleteShortcut(item: TemplateShortcut){
        commandDao.deleteShortcut(item.id)
    }

    suspend fun deleteAllShortcuts() {
        commandDao.deleteAllShortcuts()
    }

    suspend fun deleteAll(){
        commandDao.deleteAll()
    }


    suspend fun update(item: CommandTemplate){
        commandDao.update(item)
    }

}