package com.example.handa

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH

data class Job(
    val id: Int,
    val title: String,
    val description: String,
    val category: Int?,
    val status: String,
    val created_at: String,
    val client_name: String?
)

data class Category(val id: Int, val name: String)

data class JobRequest(val title: String, val description: String, val category: Int?)

data class LoginRequest(val username: String, val password: String)

data class RegisterRequest(
    val username: String,
    val password: String,
    val full_name: String,
    val phone: String,
    val role: String
)

data class AuthResponse(
    val id: Int,
    val username: String,
    val full_name: String?,
    val role: String,
    val phone: String?,
    val token: String?
)

data class ProfileDto(
    val id: Int,
    val name: String?,
    val role: String,
    val phone: String?,
    val bio: String?,
    val skills: String?,
    val service_area: String?,
    val category: Int?,
    val category_name: String?,
    val experience_years: Int?,
    val is_verified: Boolean
)

data class ProfileUpdate(
    val phone: String?,
    val bio: String?,
    val skills: String?,
    val service_area: String?,
    val category: Int?,
    val experience_years: Int?
)
interface Api {
    @GET("api/jobs/")
    suspend fun getJobs(): List<Job>

    @GET("api/categories/")
    suspend fun getCategories(): List<Category>

    @POST("api/jobs/")
    suspend fun createJob(@Body job: JobRequest): Job

    @POST("api/login/")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("api/register/")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @GET("api/providers/")
    suspend fun getProviders(): List<ProfileDto>

    @GET("api/profile/")
    suspend fun getMyProfile(): ProfileDto

    @PATCH("api/profile/")
    suspend fun updateProfile(@Body body: ProfileUpdate): ProfileDto
}

// Saves the login on the phone
object Session {
    private var prefs: SharedPreferences? = null
    var token: String? = null
    var role: String = ""
    var name: String = ""

    fun init(context: Context) {
        prefs = context.getSharedPreferences("handa", Context.MODE_PRIVATE)
        token = prefs?.getString("token", null)
        role = prefs?.getString("role", "") ?: ""
        name = prefs?.getString("name", "") ?: ""
    }

    fun save(r: AuthResponse) {
        token = r.token
        role = r.role
        name = if (!r.full_name.isNullOrBlank()) r.full_name else r.username
        prefs?.edit()
            ?.putString("token", token)
            ?.putString("role", role)
            ?.putString("name", name)
            ?.apply()
    }

    fun clear() {
        token = null
        role = ""
        name = ""
        prefs?.edit()?.remove("token")?.remove("role")?.remove("name")?.apply()
    }
}

object ApiClient {
    // Change only this line when the server address changes
    const val BASE_URL = "http://10.198.128.96:8000/"

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val builder = chain.request().newBuilder()
            Session.token?.let { builder.addHeader("Authorization", "Token $it") }
            chain.proceed(builder.build())
        }
        .build()

    val api: Api = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(Api::class.java)
}

// Makes a simple error message from the server answer
fun errorText(e: Exception): String {
    if (e is HttpException) {
        val body = e.response()?.errorBody()?.string().orEmpty()
        if (body.isNotBlank()) {
            return body.replace(Regex("[\\[\\]{}\"]"), "").take(200)
        }
        return "Server error ${e.code()}"
    }
    return e.message ?: "Something went wrong"
}