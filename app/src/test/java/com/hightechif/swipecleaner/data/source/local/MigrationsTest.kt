package com.hightechif.swipecleaner.data.source.local

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class MigrationsTest {

    private lateinit var sut: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        createVersion1Database(context)
        sut = Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        sut.close()
    }

    @Test
    fun `migration keeps kept photos when upgrading from version 1`() = runTest {
        // Arrange / Act
        val result = sut.keptPhotoDao().getAllKeptPhotos()

        // Assert
        assertThat(result).containsExactly(KeptPhotoEntity(uri = "content://media/1", keptAt = 1000L))
    }

    @Test
    fun `migration adds a usable trash table when upgrading from version 1`() = runTest {
        // Arrange
        val entity = TrashedPhotoEntity(uri = "content://media/2", trashedAt = 2000L)

        // Act
        sut.trashedPhotoDao().insertTrashedPhoto(entity)

        // Assert
        assertThat(sut.trashedPhotoDao().getAllTrashedPhotos()).containsExactly(entity)
    }

    private fun createVersion1Database(context: Context) {
        val file = context.getDatabasePath(DATABASE_NAME)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE `kept_photos` (`uri` TEXT NOT NULL, `keptAt` INTEGER NOT NULL, PRIMARY KEY(`uri`))")
            db.execSQL("INSERT INTO kept_photos VALUES ('content://media/1', 1000)")
            db.version = 1
        }
    }

    private companion object {
        const val DATABASE_NAME = "migration_test.db"
    }
}
