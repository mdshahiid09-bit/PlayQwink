package com.playqwink.free.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.BannerItem
import com.playqwink.free.data.model.BrandingConfig
import com.playqwink.free.data.model.EconomicsConfig
import com.playqwink.free.data.model.FeaturesConfig
import com.playqwink.free.data.model.MaintenanceConfig
import com.playqwink.free.data.model.OnboardingSlide
import com.playqwink.free.data.model.PagesConfig
import com.playqwink.free.data.model.SupportProvider
import com.playqwink.free.data.model.UpdateConfig
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigRepository @Inject constructor(
    private val db: FirebaseDatabase
) {
    fun observeConfig(): Flow<AppConfigState> = callbackFlow {
        val ref = db.getReference("config")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val branding = snapshot.child("branding").getValue(BrandingConfig::class.java) ?: BrandingConfig()
                val features = snapshot.child("features").getValue(FeaturesConfig::class.java) ?: FeaturesConfig()
                val maintenance = snapshot.child("maintenance").getValue(MaintenanceConfig::class.java) ?: MaintenanceConfig()
                val update = snapshot.child("update").getValue(UpdateConfig::class.java) ?: UpdateConfig()
                val economics = snapshot.child("economics").getValue(EconomicsConfig::class.java) ?: EconomicsConfig()
                val pages = snapshot.child("pages").getValue(PagesConfig::class.java) ?: PagesConfig()

                val strings = snapshot.child("strings").children.mapNotNull { child ->
                    val k = child.key ?: return@mapNotNull null
                    val v = child.getValue(String::class.java) ?: return@mapNotNull null
                    k to v
                }.toMap()

                val onboarding = snapshot.child("onboarding").children.mapNotNull { child ->
                    child.getValue(OnboardingSlide::class.java)?.copy(id = child.key.orEmpty())
                }.filter { it.enabled }.sortedBy { it.order }

                val banners = snapshot.child("banners").children.mapNotNull { child ->
                    child.getValue(BannerItem::class.java)?.copy(id = child.key.orEmpty())
                }.filter { it.enabled }.sortedBy { it.order }

                val support = snapshot.child("support").children.mapNotNull { child ->
                    child.getValue(SupportProvider::class.java)?.copy(id = child.key.orEmpty())
                }.filter { it.enabled }.sortedBy { it.order }

                trySend(
                    AppConfigState(
                        branding = branding,
                        strings = strings,
                        features = features,
                        maintenance = maintenance,
                        update = update,
                        economics = economics,
                        onboarding = onboarding,
                        banners = banners,
                        supportProviders = support,
                        pages = pages,
                        loaded = true
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(AppConfigState(loaded = true))
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }
}
