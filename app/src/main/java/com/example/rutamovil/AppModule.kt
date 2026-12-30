package com.example.rutamovil.di

import android.content.Context
import androidx.room.Room
import com.example.rutamovil.data.api.GoogleMapsApi
import com.example.rutamovil.data.database.RoutineDao
import com.example.rutamovil.data.database.RutaDao
import com.example.rutamovil.data.database.RutaDatabase
import com.example.rutamovil.data.provider.GoogleMapsRouteProvider
import com.example.rutamovil.data.repository.FavoritesRepository
import com.example.rutamovil.repository.HistoryRepository
import com.example.rutamovil.repository.ReminderRepository
import com.example.rutamovil.repository.RouteRepository
import com.example.rutamovil.repository.SupabaseRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.example.rutamovil.data.mapper.LocationUiMapper
import com.example.rutamovil.usecases.PredictTrafficUseCase
import com.example.rutamovil.usecases.route.CalculateRouteUseCase
import com.example.rutamovil.usecases.route.SaveRouteHistoryUseCase
import com.example.rutamovil.data.provider.OrsRouteProvider
import com.example.rutamovil.usecases.Favorites.GetFavoriteRoutesUseCase
import com.example.rutamovil.usecases.reminders.ScheduleReminderUseCase

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): RutaDatabase =
        Room.databaseBuilder(context, RutaDatabase::class.java, "rutas_database").build()

    @Provides fun provideRutaDao(db: RutaDatabase): RutaDao = db.rutaDao()
    @Provides fun provideRoutineDao(db: RutaDatabase): RoutineDao = db.routineDao()

    @Provides @Singleton fun provideGoogleMapsApi() = GoogleMapsApi()
    @Provides @Singleton fun provideSupabaseRepository() = SupabaseRepository()

    @Provides @Singleton
    fun provideRouteRepository(api: GoogleMapsApi, rutaDao: RutaDao, routineDao: RoutineDao) =
        RouteRepository(OrsRouteProvider(), api, rutaDao, routineDao)
    @Provides fun provideFavoritesRepository(dao: RutaDao) = FavoritesRepository(dao)
    @Provides fun provideReminderRepository(dao: RutaDao) = ReminderRepository(dao)
    @Provides fun provideCalculateRouteUseCase(repo: RouteRepository) = CalculateRouteUseCase(repo)
    @Provides fun providePredictTrafficUseCase(repo: RouteRepository) = PredictTrafficUseCase(repo)
    @Provides fun provideSaveRouteHistoryUseCase(repo: HistoryRepository) = SaveRouteHistoryUseCase(repo)
    @Provides fun provideLocationUiMapper() = LocationUiMapper()
    @Provides fun provideHistoryRepository(dao: RutaDao) = HistoryRepository(dao)
    @Provides fun provideGetFavoriteRoutesUseCase(dao: RutaDao) = GetFavoriteRoutesUseCase(dao)
    @Provides fun provideScheduleReminderUseCase(repo: ReminderRepository, @ApplicationContext context: Context) =
        ScheduleReminderUseCase(repo, context)
}