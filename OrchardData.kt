package com.orchardmanager

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "trees", indices = [Index(value = ["treeCode"], unique = true)])
data class TreeRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeCode: String,
    val blockName: String,
    val species: String,
    val variety: String,
    val status: String,
    val plantedYear: Int?,
    val latitude: Double?,
    val longitude: Double?,
    val notes: String = ""
)

@Entity(tableName = "harvests")
data class HarvestRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeCode: String,
    val harvestDate: String,
    val quantityKg: Double,
    val grade: String,
    val salePricePerKg: Double,
    val notes: String = ""
)

@Entity(tableName = "losses")
data class LossRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val treeCode: String,
    val lossDate: String,
    val quantityKg: Double,
    val reason: String,
    val notes: String = ""
)

@Dao
interface OrchardDao {
    @Query("SELECT * FROM trees ORDER BY blockName, treeCode")
    fun trees(): Flow<List<TreeRecord>>
    @Query("SELECT COUNT(*) FROM trees WHERE blockName = :blockName")
    suspend fun countTreesInBlock(blockName: String): Int
    @Query("SELECT * FROM harvests ORDER BY harvestDate DESC")
    fun harvests(): Flow<List<HarvestRecord>>
    @Query("SELECT * FROM losses ORDER BY lossDate DESC")
    fun losses(): Flow<List<LossRecord>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTree(tree: TreeRecord)
    @Insert
    suspend fun addHarvest(record: HarvestRecord)
    @Insert
    suspend fun addLoss(record: LossRecord)
    @Query("DELETE FROM trees WHERE id = :id")
    suspend fun deleteTree(id: Long)
}

@Database(entities = [TreeRecord::class, HarvestRecord::class, LossRecord::class], version = 1, exportSchema = false)
abstract class OrchardDatabase : RoomDatabase() {
    abstract fun dao(): OrchardDao
    companion object {
        @Volatile private var INSTANCE: OrchardDatabase? = null
        fun get(context: Context): OrchardDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, OrchardDatabase::class.java, "orchard_manager.db")
                .fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}
