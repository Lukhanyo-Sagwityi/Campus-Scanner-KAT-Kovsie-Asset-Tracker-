package com.lsagwityi.campusscanner.network;

import com.lsagwityi.campusscanner.AssetModel;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ApiService {

    @GET("assets")
    Call<List<AssetModel>> getAssetsSince(@Query("since") String isoTimestamp);

    @POST("assets")
    Call<AssetModel> postAsset(@Body AssetModel asset);
}
