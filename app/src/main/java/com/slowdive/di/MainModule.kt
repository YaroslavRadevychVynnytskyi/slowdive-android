package com.slowdive.di

import android.content.Context
import com.slowdive.core.data.TokenManager
import com.slowdive.main.api.MusicRecommendationsApi
import com.slowdive.main.api.SpotifyApi
import com.slowdive.main.auth.SpotifyAuthApi
import com.slowdive.main.auth.SpotifyAuthManager
import com.slowdive.main.data.MusicRecommendationRepository
import com.slowdive.main.data.SpotifyRepository
import com.slowdive.main.service.SpotifyService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MainModule {

    @Provides
    @Singleton
    @Named("spotifyAuthRetrofit")
    fun provideSpotifyAuthRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://accounts.spotify.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideSpotifyAuthApi(@Named("spotifyAuthRetrofit") retrofit: Retrofit): SpotifyAuthApi {
        return retrofit.create(SpotifyAuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideSpotifyAuthManager(
        @ApplicationContext context: Context,
        spotifyAuthApi: SpotifyAuthApi
    ): SpotifyAuthManager {
        return SpotifyAuthManager(context, spotifyAuthApi)
    }

    @Provides
    @Singleton
    fun provideSpotifyRepository(
        spotifyApi: SpotifyApi,
        spotifyAuthManager: SpotifyAuthManager
    ): SpotifyRepository {
        return SpotifyRepository(spotifyApi, spotifyAuthManager)
    }
    
    @Provides
    @Singleton
    fun provideMusicRecommendationRepository(
        musicRecommendationsApi: MusicRecommendationsApi,
        tokenManager: TokenManager
    ): MusicRecommendationRepository {
        return MusicRecommendationRepository(musicRecommendationsApi, tokenManager)
    }
    
    @Provides
    @Singleton
    fun provideSpotifyService(@ApplicationContext context: Context): SpotifyService {
        return SpotifyService(context)
    }
}