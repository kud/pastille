package app.beansontoast.pastille.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY position ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY position ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun rename(id: Long, name: String, now: Long)

    @Query("UPDATE categories SET position = :position, updatedAt = :now WHERE id = :id")
    suspend fun updatePosition(id: Long, position: Int, now: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun replace(entity: CategoryEntity): Long

    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun setName(id: Long, name: String)

    @Query("SELECT MAX(position) FROM categories")
    suspend fun maxPosition(): Int?

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}
