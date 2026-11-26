package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AccountStatus
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.ListingCategory
import com.example.data.model.ListingReport
import com.example.data.model.ListingStatus
import com.example.data.model.MoroccanCity
import com.example.data.model.ReportReason
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.model.WeightUnit
import com.example.data.sample.MoroccanCitiesData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.retourCargoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "retour_cargo_marketplace_prefs"
)

data class StoredAuthRecord(
    val account: UserAccount,
    val saltBase64: String,
    val passwordHashBase64: String
)

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val ACTIVE_USER_NAME = stringPreferencesKey("active_user_name")
        val ACTIVE_USER_COMPANY = stringPreferencesKey("active_user_company")
        val ACTIVE_USER_PHONE = stringPreferencesKey("active_user_phone")
        val ACTIVE_USER_EMAIL = stringPreferencesKey("active_user_email")
        val ACTIVE_USER_CITY_ID = stringPreferencesKey("active_user_city_id")
        val ACTIVE_USER_CITY_AR = stringPreferencesKey("active_user_city_ar")
        val ACTIVE_USER_CITY_FR = stringPreferencesKey("active_user_city_fr")
        val ACTIVE_USER_ROLE = stringPreferencesKey("active_user_role")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")

        val REGISTERED_ACCOUNTS_JSON = stringPreferencesKey("registered_accounts_json")
        val CUSTOM_CITIES_JSON = stringPreferencesKey("custom_cities_json")
        val MY_TRUCKS_JSON = stringPreferencesKey("user_trucks_json")
        val MY_CARGO_JSON = stringPreferencesKey("user_cargo_json")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_listing_ids")
        val BLOCKED_IDS = stringSetPreferencesKey("blocked_listing_ids")
        val READ_NOTIFICATION_IDS = stringSetPreferencesKey("read_notification_ids")
        val REPORTS_JSON = stringPreferencesKey("listing_reports_json")
        val REVIEWS_JSON = stringPreferencesKey("transport_reviews_json")
    }

    val appPreferencesFlow: Flow<AppPreferences> = context.retourCargoDataStore.data.map { prefs ->
        val cityId = prefs[Keys.ACTIVE_USER_CITY_ID]
        val cityAr = prefs[Keys.ACTIVE_USER_CITY_AR]
        val cityFr = prefs[Keys.ACTIVE_USER_CITY_FR]
        val homeCity = if (!cityAr.isNullOrBlank() && !cityFr.isNullOrBlank()) {
            MoroccanCitiesData.findByIdOrCustom(cityId, cityAr, cityFr)
        } else {
            null
        }
        val role = prefs[Keys.ACTIVE_USER_ROLE]?.let { raw ->
            UserRole.entries.firstOrNull { it.name == raw }
        } ?: UserRole.BOTH

        AppPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            activeUser = UserAccount(
                id = prefs[Keys.ACTIVE_USER_ID] ?: "guest_local",
                fullName = prefs[Keys.ACTIVE_USER_NAME] ?: "",
                companyName = prefs[Keys.ACTIVE_USER_COMPANY] ?: "",
                phoneNumber = prefs[Keys.ACTIVE_USER_PHONE] ?: "",
                email = prefs[Keys.ACTIVE_USER_EMAIL] ?: "",
                homeCity = homeCity,
                role = role,
                status = AccountStatus.ACTIVE,
                isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false
            )
        )
    }

    val customCitiesFlow: Flow<List<MoroccanCity>> = context.retourCargoDataStore.data.map { prefs ->
        decodeCities(prefs[Keys.CUSTOM_CITIES_JSON])
    }

    val myTruckListingsFlow: Flow<List<TruckListing>> = context.retourCargoDataStore.data.map { prefs ->
        decodeTrucks(prefs[Keys.MY_TRUCKS_JSON])
    }

    val myCargoRequestsFlow: Flow<List<CargoRequest>> = context.retourCargoDataStore.data.map { prefs ->
        decodeCargo(prefs[Keys.MY_CARGO_JSON])
    }

    val favoriteIdsFlow: Flow<Set<String>> = context.retourCargoDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_IDS] ?: emptySet()
    }

    val blockedIdsFlow: Flow<Set<String>> = context.retourCargoDataStore.data.map { prefs ->
        prefs[Keys.BLOCKED_IDS] ?: emptySet()
    }

    val readNotificationIdsFlow: Flow<Set<String>> = context.retourCargoDataStore.data.map { prefs ->
        prefs[Keys.READ_NOTIFICATION_IDS] ?: emptySet()
    }

    val registeredAccountsFlow: Flow<List<StoredAuthRecord>> = context.retourCargoDataStore.data.map { prefs ->
        decodeAccounts(prefs[Keys.REGISTERED_ACCOUNTS_JSON])
    }

    val reportsFlow: Flow<List<ListingReport>> = context.retourCargoDataStore.data.map { prefs ->
        decodeReports(prefs[Keys.REPORTS_JSON])
    }

    val reviewsFlow: Flow<List<TransportReview>> = context.retourCargoDataStore.data.map { prefs ->
        decodeReviews(prefs[Keys.REVIEWS_JSON])
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun saveActiveUser(account: UserAccount) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_USER_ID] = account.id
            prefs[Keys.ACTIVE_USER_NAME] = account.fullName
            prefs[Keys.ACTIVE_USER_COMPANY] = account.companyName
            prefs[Keys.ACTIVE_USER_PHONE] = account.phoneNumber
            prefs[Keys.ACTIVE_USER_EMAIL] = account.email
            prefs[Keys.ACTIVE_USER_ROLE] = account.role.name
            prefs[Keys.IS_LOGGED_IN] = account.isLoggedIn
            if (account.homeCity != null) {
                prefs[Keys.ACTIVE_USER_CITY_ID] = account.homeCity.id
                prefs[Keys.ACTIVE_USER_CITY_AR] = account.homeCity.nameAr
                prefs[Keys.ACTIVE_USER_CITY_FR] = account.homeCity.nameFr
            } else {
                prefs.remove(Keys.ACTIVE_USER_CITY_ID)
                prefs.remove(Keys.ACTIVE_USER_CITY_AR)
                prefs.remove(Keys.ACTIVE_USER_CITY_FR)
            }
        }
    }

    suspend fun saveRegisteredAccounts(records: List<StoredAuthRecord>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.REGISTERED_ACCOUNTS_JSON] = encodeAccounts(records)
        }
    }

    suspend fun saveCustomCities(cities: List<MoroccanCity>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_CITIES_JSON] = encodeCities(cities)
        }
    }

    suspend fun saveMyTruckListings(items: List<TruckListing>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.MY_TRUCKS_JSON] = encodeTrucks(items)
        }
    }

    suspend fun saveMyCargoRequests(items: List<CargoRequest>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.MY_CARGO_JSON] = encodeCargo(items)
        }
    }

    suspend fun setFavoriteIds(ids: Set<String>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.FAVORITE_IDS] = ids
        }
    }

    suspend fun setBlockedIds(ids: Set<String>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.BLOCKED_IDS] = ids
        }
    }

    suspend fun markNotificationsRead(ids: Set<String>) {
        context.retourCargoDataStore.edit { prefs ->
            val current = prefs[Keys.READ_NOTIFICATION_IDS] ?: emptySet()
            prefs[Keys.READ_NOTIFICATION_IDS] = current + ids
        }
    }

    suspend fun saveReports(reports: List<ListingReport>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.REPORTS_JSON] = encodeReports(reports)
        }
    }

    suspend fun saveReviews(reviews: List<TransportReview>) {
        context.retourCargoDataStore.edit { prefs ->
            prefs[Keys.REVIEWS_JSON] = encodeReviews(reviews)
        }
    }

    private fun encodeCity(city: MoroccanCity): JSONObject = JSONObject().apply {
        put("id", city.id)
        put("ar", city.nameAr)
        put("fr", city.nameFr)
    }

    private fun decodeCity(obj: JSONObject): MoroccanCity =
        MoroccanCitiesData.findByIdOrCustom(
            id = obj.optString("id"),
            nameAr = obj.optString("ar"),
            nameFr = obj.optString("fr")
        )

    private fun encodeCities(cities: List<MoroccanCity>): String {
        val arr = JSONArray()
        cities.forEach { arr.put(encodeCity(it)) }
        return arr.toString()
    }

    private fun decodeCities(raw: String?): List<MoroccanCity> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(decodeCity(arr.getJSONObject(i)))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeTrucks(list: List<TruckListing>): String {
        val array = JSONArray()
        list.forEach { t ->
            array.put(JSONObject().apply {
                put("id", t.id)
                put("ownerId", t.ownerId)
                put("dep", encodeCity(t.departureCity))
                put("dest", encodeCity(t.destinationCity))
                put("date", t.travelDateIso)
                put("type", t.truckType.key)
                put("cap", t.availableCapacityTons)
                put("accepted", JSONArray(t.acceptedCargoTypes.map { it.key }))
                put("space", t.availableSpaceDescription)
                if (t.askingPriceMad != null) put("price", t.askingPriceMad)
                put("neg", t.isPriceNegotiable)
                put("infoAr", t.additionalInfoAr)
                put("infoFr", t.additionalInfoFr)
                put("driver", t.driverName)
                if (t.companyName != null) put("company", t.companyName)
                put("phone", t.phoneNumber)
                put("status", t.status.key)
                put("created", t.createdAtMillis)
            })
        }
        return array.toString()
    }

    private fun decodeTrucks(raw: String?): List<TruckListing> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val acceptedArr = o.optJSONArray("accepted")
                    val accepted = buildSet {
                        if (acceptedArr != null) {
                            for (j in 0 until acceptedArr.length()) {
                                add(CargoType.fromKey(acceptedArr.optString(j)))
                            }
                        }
                    }.ifEmpty { setOf(CargoType.GENERAL) }

                    add(
                        TruckListing(
                            id = o.getString("id"),
                            ownerId = o.optString("ownerId", "guest_local"),
                            departureCity = decodeCity(o.getJSONObject("dep")),
                            destinationCity = decodeCity(o.getJSONObject("dest")),
                            travelDateIso = o.getString("date"),
                            truckType = TruckType.fromKey(o.optString("type")),
                            availableCapacityTons = o.optDouble("cap", 10.0),
                            acceptedCargoTypes = accepted,
                            availableSpaceDescription = o.optString("space"),
                            askingPriceMad = if (o.has("price")) o.getInt("price") else null,
                            isPriceNegotiable = o.optBoolean("neg", true),
                            additionalInfoAr = o.optString("infoAr"),
                            additionalInfoFr = o.optString("infoFr"),
                            driverName = o.optString("driver"),
                            companyName = if (o.has("company")) o.getString("company") else null,
                            phoneNumber = o.optString("phone"),
                            isSample = false,
                            status = ListingStatus.fromKey(o.optString("status")),
                            createdAtMillis = o.optLong("created", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCargo(list: List<CargoRequest>): String {
        val array = JSONArray()
        list.forEach { c ->
            array.put(JSONObject().apply {
                put("id", c.id)
                put("ownerId", c.ownerId)
                put("dep", encodeCity(c.pickupCity))
                put("dest", encodeCity(c.destinationCity))
                put("type", c.cargoType.key)
                put("descAr", c.cargoDescriptionAr)
                put("descFr", c.cargoDescriptionFr)
                put("weight", c.weightValue)
                put("unit", c.weightUnit.key)
                put("dims", c.dimensionsOrVolume)
                put("pickupDate", c.preferredPickupDateIso)
                put("deliveryDate", c.preferredDeliveryDateIso)
                if (c.budgetMad != null) put("budget", c.budgetMad)
                put("neg", c.isPriceNegotiable)
                put("owner", c.ownerName)
                if (c.companyName != null) put("company", c.companyName)
                put("phone", c.phoneNumber)
                put("status", c.status.key)
                put("created", c.createdAtMillis)
            })
        }
        return array.toString()
    }

    private fun decodeCargo(raw: String?): List<CargoRequest> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pickup = o.optString("pickupDate", o.optString("date"))
                    add(
                        CargoRequest(
                            id = o.getString("id"),
                            ownerId = o.optString("ownerId", "guest_local"),
                            pickupCity = decodeCity(o.getJSONObject("dep")),
                            destinationCity = decodeCity(o.getJSONObject("dest")),
                            cargoType = CargoType.fromKey(o.optString("type")),
                            cargoDescriptionAr = o.optString("descAr"),
                            cargoDescriptionFr = o.optString("descFr"),
                            weightValue = o.optDouble("weight", 5.0),
                            weightUnit = WeightUnit.fromKey(o.optString("unit")),
                            dimensionsOrVolume = o.optString("dims"),
                            preferredPickupDateIso = pickup,
                            preferredDeliveryDateIso = o.optString("deliveryDate", pickup),
                            budgetMad = if (o.has("budget")) o.getInt("budget") else null,
                            isPriceNegotiable = o.optBoolean("neg", true),
                            ownerName = o.optString("owner"),
                            companyName = if (o.has("company")) o.getString("company") else null,
                            phoneNumber = o.optString("phone"),
                            isSample = false,
                            status = ListingStatus.fromKey(o.optString("status")),
                            createdAtMillis = o.optLong("created", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeAccounts(records: List<StoredAuthRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(JSONObject().apply {
                put("id", rec.account.id)
                put("name", rec.account.fullName)
                put("company", rec.account.companyName)
                put("phone", rec.account.phoneNumber)
                put("email", rec.account.email)
                put("role", rec.account.role.name)
                if (rec.account.homeCity != null) put("city", encodeCity(rec.account.homeCity))
                put("salt", rec.saltBase64)
                put("hash", rec.passwordHashBase64)
                put("created", rec.account.createdAtMillis)
            })
        }
        return arr.toString()
    }

    private fun decodeAccounts(raw: String?): List<StoredAuthRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val city = if (o.has("city")) decodeCity(o.getJSONObject("city")) else null
                    val role = UserRole.entries.firstOrNull { it.name == o.optString("role") } ?: UserRole.BOTH
                    add(
                        StoredAuthRecord(
                            account = UserAccount(
                                id = o.getString("id"),
                                fullName = o.optString("name"),
                                companyName = o.optString("company"),
                                phoneNumber = o.optString("phone"),
                                email = o.optString("email"),
                                homeCity = city,
                                role = role,
                                isLoggedIn = true,
                                createdAtMillis = o.optLong("created", System.currentTimeMillis())
                            ),
                            saltBase64 = o.getString("salt"),
                            passwordHashBase64 = o.getString("hash")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeReports(reports: List<ListingReport>): String {
        val arr = JSONArray()
        reports.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("listingId", r.listingId)
                put("cat", r.category.key)
                put("reporterId", r.reporterId)
                put("reason", r.reason.key)
                put("notes", r.notes)
                put("created", r.createdAtMillis)
            })
        }
        return arr.toString()
    }

    private fun decodeReports(raw: String?): List<ListingReport> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cat = ListingCategory.entries.firstOrNull { it.key == o.optString("cat") } ?: ListingCategory.TRUCK
                    val reason = ReportReason.entries.firstOrNull { it.key == o.optString("reason") } ?: ReportReason.MISLEADING
                    add(
                        ListingReport(
                            id = o.getString("id"),
                            listingId = o.getString("listingId"),
                            category = cat,
                            reporterId = o.optString("reporterId"),
                            reason = reason,
                            notes = o.optString("notes"),
                            createdAtMillis = o.optLong("created", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeReviews(reviews: List<TransportReview>): String {
        val arr = JSONArray()
        reviews.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("targetUserId", r.targetUserId)
                put("targetRole", r.targetRole.name)
                put("authorId", r.authorId)
                put("authorName", r.authorName)
                put("listingId", r.listingId)
                put("rating", r.rating)
                put("comment", r.comment)
                put("created", r.createdAtMillis)
            })
        }
        return arr.toString()
    }

    private fun decodeReviews(raw: String?): List<TransportReview> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val role = UserRole.entries.firstOrNull { it.name == o.optString("targetRole") } ?: UserRole.DRIVER
                    add(
                        TransportReview(
                            id = o.getString("id"),
                            targetUserId = o.getString("targetUserId"),
                            targetRole = role,
                            authorId = o.optString("authorId"),
                            authorName = o.optString("authorName"),
                            listingId = o.optString("listingId"),
                            rating = o.optInt("rating", 5),
                            comment = o.optString("comment"),
                            createdAtMillis = o.optLong("created", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
