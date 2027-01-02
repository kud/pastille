package app.beansontoast.pastille.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SnippetEntity::class, CategoryEntity::class, TagEntity::class, SnippetTagEntity::class, TombstoneEntity::class],
    version = 7,
    exportSchema = true,
)
abstract class PastilleDatabase : RoomDatabase() {
    abstract fun snippets(): SnippetDao

    abstract fun categories(): CategoryDao

    abstract fun tags(): TagDao

    abstract fun tombstones(): TombstoneDao
}
