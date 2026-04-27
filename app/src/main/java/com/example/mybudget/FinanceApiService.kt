package com.example.mybudget

import retrofit2.Call
import retrofit2.http.GET

interface FinanceApiService {
    @GET("advice")
    fun getFinanceTip(): Call<FinanceTipResponse>
}