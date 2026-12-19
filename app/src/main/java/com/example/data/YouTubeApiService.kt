package com.example.data

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubeApiService {
    @GET("search")
    suspend fun searchChannels(
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "channel",
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 1,
        @Query("key") apiKey: String
    ): Response<YouTubeSearchResponse>

    @GET("channels")
    suspend fun getChannelsById(
        @Query("part") part: String = "snippet,statistics,contentDetails",
        @Query("id") id: String,
        @Query("key") apiKey: String
    ): Response<YouTubeChannelsResponse>

    @GET("channels")
    suspend fun getChannelsByHandle(
        @Query("part") part: String = "snippet,statistics,contentDetails",
        @Query("forHandle") forHandle: String,
        @Query("key") apiKey: String
    ): Response<YouTubeChannelsResponse>

    @GET("playlistItems")
    suspend fun getPlaylistItems(
        @Query("part") part: String = "contentDetails",
        @Query("playlistId") playlistId: String,
        @Query("maxResults") maxResults: Int = 50,
        @Query("pageToken") pageToken: String? = null,
        @Query("key") apiKey: String
    ): Response<YouTubePlaylistItemsResponse>

    @GET("videos")
    suspend fun getVideos(
        @Query("part") part: String = "snippet,statistics,contentDetails",
        @Query("id") ids: String,
        @Query("key") apiKey: String
    ): Response<YouTubeVideosResponse>
}
