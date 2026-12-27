package com.example.rutamovil.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.postgrest

object SupabaseClient {
    private const val SUPABASE_URL = "https://smhrviqauqaxosqkfsap.supabase.co"
    private const val SUPABASE_ANON_KEY = "sb_publishable_8mNQsVOk2pFWeWss3-6KDw_Uj3i3WUA"

    val client: SupabaseClient = createSupabaseClient(SUPABASE_URL, SUPABASE_ANON_KEY) {
        install(Postgrest)
    }
}