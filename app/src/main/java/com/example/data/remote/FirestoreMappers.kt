package com.example.data.remote

import com.example.data.model.AccountStatus
import com.example.data.model.AppNotificationItem
import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.ListingCategory
import com.example.data.model.ListingReport
import com.example.data.model.ListingStatus
import com.example.data.model.MoroccanCity
import com.example.data.model.NotificationType
import com.example.data.model.ReportReason
import com.example.data.model.TransportReview
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.UserAccount
import com.example.data.model.UserRole
import com.example.data.model.WeightUnit
import com.example.data.sample.MoroccanCitiesData
import com.example.domain.InputSanitizer
import com.example.domain.ListingValidator
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

object FirestoreMappers {

    private const val CUSTOM_TRUCK_TYPE_PREFIX = "[[custom_truck_type:"
    private const val CUSTOM_CARGO_TYPE_PREFIX = "[[other_cargo_type:"
    private const val CUSTOM_MARKER_SUFFIX = "]]"

    internal fun sanitizeCustomTypeLabel(raw: String): String {
        return InputSanitizer.sanitizeSingleLine(raw, ListingValidator.MAX_CUSTOM_TYPE_LEN)
            .replace("[[", "")
            .replace("]]", "")
            .trim()
    }

    internal fun encodeTextWithCustomPrefix(
        prefix: String,
        customValue: String,
        body: String,
        maxLength: Int = ListingValidator.MAX_DESCRIPTION_LEN
    ): String {
        val cleanCustom = sanitizeCustomTypeLabel(customValue)
        val cleanBody = InputSanitizer.sanitizeMultiline(body, maxLength)
        if (cleanCustom.isEmpty()) return cleanBody
        val header = "$prefix$cleanCustom$CUSTOM_MARKER_SUFFIX"
        if (cleanBody.isEmpty()) return header.take(maxLength)
        val remaining = (maxLength - header.length - 1).coerceAtLeast(0)
        return if (remaining == 0) {
            header.take(maxLength)
        } else {
            "$header\n${cleanBody.take(remaining).trimEnd()}"
        }
    }

    internal fun extractCustomPrefix(prefix: String, raw: String): Pair<String?, String> {
        val trimmed = raw.trimStart()
        if (!trimmed.startsWith(prefix)) return null to raw
        val endIdx = trimmed.indexOf(CUSTOM_MARKER_SUFFIX, startIndex = prefix.length)
        if (endIdx < 0) return null to raw
        val customVal = trimmed.substring(prefix.length, endIdx).trim()
        val remainder = trimmed.substring(endIdx + CUSTOM_MARKER_SUFFIX.length)
            .removePrefix("\r\n")
            .removePrefix("\n")
            .trimStart()
        return customVal to remainder
    }

    fun cityToMap(city: MoroccanCity): Map<String, Any> {
        return mapOf(
            "id" to InputSanitizer.sanitizeSingleLine(city.id, 80),
            "nameAr" to InputSanitizer.sanitizeSingleLine(city.nameAr, 80),
            "nameFr" to InputSanitizer.sanitizeSingleLine(city.nameFr, 80),
            "regionAr" to InputSanitizer.sanitizeSingleLine(city.regionAr, 100),
            "regionFr" to InputSanitizer.sanitizeSingleLine(city.regionFr, 100),
            "custom" to city.isCustom
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToCity(raw: Any?): MoroccanCity? {
        val map = raw as? Map<String, Any?> ?: return null
        val id = map["id"] as? String ?: return null
        val nameAr = map["nameAr"] as? String ?: return null
        val nameFr = map["nameFr"] as? String ?: return null
        val regionAr = map["regionAr"] as? String ?: ""
        val regionFr = map["regionFr"] as? String ?: ""
        val isCustom = map["custom"] as? Boolean ?: false
        return MoroccanCitiesData.findById(id) ?: MoroccanCity(
            id = id,
            nameAr = nameAr,
            nameFr = nameFr,
            regionAr = regionAr,
            regionFr = regionFr,
            isCustom = isCustom
        )
    }

    fun customCityToCreateMap(city: MoroccanCity, creatorUid: String): Map<String, Any> {
        return mapOf(
            "id" to InputSanitizer.sanitizeSingleLine(city.id, 80),
            "nameAr" to InputSanitizer.sanitizeSingleLine(city.nameAr, 80),
            "nameFr" to InputSanitizer.sanitizeSingleLine(city.nameFr, 80),
            "regionAr" to InputSanitizer.sanitizeSingleLine(city.regionAr, 100),
            "regionFr" to InputSanitizer.sanitizeSingleLine(city.regionFr, 100),
            "custom" to true,
            "createdBy" to creatorUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToCustomCity(doc: DocumentSnapshot): MoroccanCity? {
        val data = doc.data ?: return null
        val nameAr = data["nameAr"] as? String ?: return null
        val nameFr = data["nameFr"] as? String ?: return null
        return MoroccanCity(
            id = (data["id"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id,
            nameAr = nameAr,
            nameFr = nameFr,
            regionAr = data["regionAr"] as? String ?: "",
            regionFr = data["regionFr"] as? String ?: "",
            isCustom = data["custom"] as? Boolean ?: true
        )
    }

    fun userProfileToCreateMap(account: UserAccount, fcmToken: String? = null): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to account.id,
            "fullName" to InputSanitizer.sanitizeSingleLine(account.fullName, 100),
            "companyName" to InputSanitizer.sanitizeSingleLine(account.companyName, 120),
            "phoneNumber" to InputSanitizer.sanitizePhone(account.phoneNumber, 25),
            "verifiedPhones" to account.verifiedPhones.distinct().take(20),
            "email" to InputSanitizer.sanitizeEmail(account.email, 160),
            "homeCity" to account.homeCity?.let { cityToMap(it) },
            "role" to account.role.name,
            "status" to AccountStatus.ACTIVE.name,
            "fcmToken" to fcmToken?.takeIf { it.isNotBlank() }?.take(512),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun userProfileToUpdateMap(account: UserAccount): Map<String, Any> {
        val raw = mutableMapOf<String, Any>(
            "fullName" to InputSanitizer.sanitizeSingleLine(account.fullName, 100),
            "companyName" to InputSanitizer.sanitizeSingleLine(account.companyName, 120),
            "phoneNumber" to InputSanitizer.sanitizePhone(account.phoneNumber, 25),
            "email" to InputSanitizer.sanitizeEmail(account.email, 160),
            "verifiedPhones" to account.verifiedPhones.distinct().take(20),
            "role" to account.role.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        raw["homeCity"] = account.homeCity?.let { cityToMap(it) } ?: FieldValue.delete()
        return raw
    }

    fun docToUserAccount(
        doc: DocumentSnapshot,
        isAnonymous: Boolean = false,
        isPhoneVerified: Boolean = false
    ): UserAccount? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val uid = (data["userId"] as? String)?.takeIf { it.isNotBlank() } ?: doc.id
        val role = UserRole.entries.firstOrNull { it.name == data["role"] as? String } ?: UserRole.BOTH
        val status = AccountStatus.entries.firstOrNull { it.name == data["status"] as? String }
            ?: AccountStatus.ACTIVE
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        return UserAccount(
            id = uid,
            fullName = data["fullName"] as? String ?: "",
            companyName = data["companyName"] as? String ?: "",
            phoneNumber = data["phoneNumber"] as? String ?: "",
            email = data["email"] as? String ?: "",
            homeCity = mapToCity(data["homeCity"]),
            role = role,
            status = status,
            isLoggedIn = true,
            isAnonymous = isAnonymous,
            isPhoneVerified = isPhoneVerified,
            createdAtMillis = createdMillis,
            verifiedPhones = (data["verifiedPhones"] as? List<*>)?.filterIsInstance<String>().orEmpty()
        )
    }

    fun truckToCreateMap(listing: TruckListing, uid: String): Map<String, Any> {
        val encodedInfoAr = if (listing.truckType == TruckType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, listing.customTruckType, listing.additionalInfoAr)
        } else {
            InputSanitizer.sanitizeMultiline(listing.additionalInfoAr, 1000)
        }
        val encodedInfoFr = if (listing.truckType == TruckType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, listing.customTruckType, listing.additionalInfoFr)
        } else {
            InputSanitizer.sanitizeMultiline(listing.additionalInfoFr, 1000)
        }
        val raw = mutableMapOf<String, Any?>(
            "ownerId" to uid,
            "departureCity" to cityToMap(listing.departureCity),
            "destinationCity" to cityToMap(listing.destinationCity),
            "travelDateIso" to listing.travelDateIso,
            "truckType" to listing.truckType.key,
            "availableCapacityTons" to listing.availableCapacityTons,
            "acceptedCargoTypes" to listing.acceptedCargoTypes.map { it.key }.ifEmpty { listOf(CargoType.GENERAL.key) },
            "customAcceptedCargoType" to InputSanitizer.sanitizeSingleLine(listing.customAcceptedCargoType, 120),
            "departureTime" to InputSanitizer.sanitizeSingleLine(listing.departureTime, 20),
            "availableSpaceDescription" to InputSanitizer.sanitizeSingleLine(listing.availableSpaceDescription, 300),
            "askingPriceMad" to listing.askingPriceMad,
            "priceNegotiable" to listing.isPriceNegotiable,
            "additionalInfoAr" to encodedInfoAr,
            "additionalInfoFr" to encodedInfoFr,
            "driverName" to InputSanitizer.sanitizeSingleLine(listing.driverName, 100),
            "companyName" to listing.companyName?.let { InputSanitizer.sanitizeSingleLine(it, 120) }?.takeIf { it.isNotBlank() },
            "phoneNumber" to ListingValidator.normalizeMoroccanPhoneToE164(listing.phoneNumber),
            "verified" to listing.verified,
            "reportCount" to listing.reportCount.coerceAtLeast(0),
            "deviceId" to listing.deviceId,
            "status" to ListingStatus.ACTIVE.key,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun truckToUpdateMap(listing: TruckListing): Map<String, Any> {
        val encodedInfoAr = if (listing.truckType == TruckType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, listing.customTruckType, listing.additionalInfoAr)
        } else {
            InputSanitizer.sanitizeMultiline(listing.additionalInfoAr, 1000)
        }
        val encodedInfoFr = if (listing.truckType == TruckType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, listing.customTruckType, listing.additionalInfoFr)
        } else {
            InputSanitizer.sanitizeMultiline(listing.additionalInfoFr, 1000)
        }
        val raw = mutableMapOf<String, Any>(
            "departureCity" to cityToMap(listing.departureCity),
            "destinationCity" to cityToMap(listing.destinationCity),
            "travelDateIso" to listing.travelDateIso,
            "truckType" to listing.truckType.key,
            "availableCapacityTons" to listing.availableCapacityTons,
            "acceptedCargoTypes" to listing.acceptedCargoTypes.map { it.key }.ifEmpty { listOf(CargoType.GENERAL.key) },
            "customAcceptedCargoType" to InputSanitizer.sanitizeSingleLine(listing.customAcceptedCargoType, 120),
            "departureTime" to InputSanitizer.sanitizeSingleLine(listing.departureTime, 20),
            "availableSpaceDescription" to InputSanitizer.sanitizeSingleLine(listing.availableSpaceDescription, 300),
            "priceNegotiable" to listing.isPriceNegotiable,
            "additionalInfoAr" to encodedInfoAr,
            "additionalInfoFr" to encodedInfoFr,
            "driverName" to InputSanitizer.sanitizeSingleLine(listing.driverName, 100),
            "phoneNumber" to ListingValidator.normalizeMoroccanPhoneToE164(listing.phoneNumber),
            "status" to listing.status.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        raw["askingPriceMad"] = listing.askingPriceMad ?: FieldValue.delete()
        val cleanCompany = listing.companyName?.let { InputSanitizer.sanitizeSingleLine(it, 120) }
            ?.takeIf { it.isNotBlank() }
        raw["companyName"] = cleanCompany ?: FieldValue.delete()
        return raw
    }

    fun docToTruckListing(doc: DocumentSnapshot): TruckListing? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val depCity = mapToCity(data["departureCity"]) ?: return null
        val destCity = mapToCity(data["destinationCity"]) ?: return null
        val acceptedRaw = (data["acceptedCargoTypes"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val accepted = acceptedRaw.map { CargoType.fromKey(it) }.toSet().ifEmpty { setOf(CargoType.GENERAL) }
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        val rawInfoAr = data["additionalInfoAr"] as? String ?: ""
        val rawInfoFr = data["additionalInfoFr"] as? String ?: ""
        val (customAr, cleanInfoAr) = extractCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, rawInfoAr)
        val (customFr, cleanInfoFr) = extractCustomPrefix(CUSTOM_TRUCK_TYPE_PREFIX, rawInfoFr)
        val truckType = TruckType.fromKey(data["truckType"] as? String)
        val customTruckType = if (truckType == TruckType.OTHER) {
            (customAr ?: customFr ?: "").trim()
        } else {
            ""
        }
        return TruckListing(
            id = doc.id,
            ownerId = data["ownerId"] as? String ?: "",
            departureCity = depCity,
            destinationCity = destCity,
            travelDateIso = data["travelDateIso"] as? String ?: "",
            truckType = truckType,
            availableCapacityTons = (data["availableCapacityTons"] as? Number)?.toDouble() ?: 1.0,
            acceptedCargoTypes = accepted,
            customAcceptedCargoType = data["customAcceptedCargoType"] as? String ?: "",
            departureTime = data["departureTime"] as? String ?: "",
            availableSpaceDescription = data["availableSpaceDescription"] as? String ?: "",
            askingPriceMad = (data["askingPriceMad"] as? Number)?.toInt(),
            isPriceNegotiable = data["priceNegotiable"] as? Boolean ?: true,
            additionalInfoAr = cleanInfoAr,
            additionalInfoFr = cleanInfoFr,
            driverName = data["driverName"] as? String ?: "",
            companyName = data["companyName"] as? String,
            phoneNumber = data["phoneNumber"] as? String ?: "",
            isSample = false,
            status = ListingStatus.fromKey(data["status"] as? String),
            createdAtMillis = createdMillis,
            customTruckType = customTruckType,
            verified = data["verified"] as? Boolean ?: false,
            reportCount = (data["reportCount"] as? Number)?.toInt() ?: 0,
            deviceId = data["deviceId"] as? String ?: ""
        )
    }

    fun cargoToCreateMap(request: CargoRequest, uid: String): Map<String, Any> {
        val firestoreCargoType = if (request.cargoType == CargoType.OTHER) {
            CargoType.GENERAL.key
        } else {
            request.cargoType.key
        }
        val encodedDescAr = if (request.cargoType == CargoType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, request.customCargoType, request.cargoDescriptionAr)
        } else {
            InputSanitizer.sanitizeMultiline(request.cargoDescriptionAr, 1000)
        }
        val encodedDescFr = if (request.cargoType == CargoType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, request.customCargoType, request.cargoDescriptionFr)
        } else {
            InputSanitizer.sanitizeMultiline(request.cargoDescriptionFr, 1000)
        }
        val raw = mutableMapOf<String, Any?>(
            "ownerId" to uid,
            "pickupCity" to cityToMap(request.pickupCity),
            "destinationCity" to cityToMap(request.destinationCity),
            "cargoType" to firestoreCargoType,
            "cargoDescriptionAr" to encodedDescAr,
            "cargoDescriptionFr" to encodedDescFr,
            "weightValue" to request.weightValue,
            "weightUnit" to request.weightUnit.key,
            "dimensionsOrVolume" to InputSanitizer.sanitizeSingleLine(request.dimensionsOrVolume, 200),
            "preferredPickupDateIso" to request.preferredPickupDateIso,
            "preferredDeliveryDateIso" to request.preferredDeliveryDateIso,
            "budgetMad" to request.budgetMad,
            "priceNegotiable" to request.isPriceNegotiable,
            "ownerName" to InputSanitizer.sanitizeSingleLine(request.ownerName, 100),
            "companyName" to request.companyName?.let { InputSanitizer.sanitizeSingleLine(it, 120) }?.takeIf { it.isNotBlank() },
            "phoneNumber" to ListingValidator.normalizeMoroccanPhoneToE164(request.phoneNumber),
            "verified" to request.verified,
            "reportCount" to request.reportCount.coerceAtLeast(0),
            "deviceId" to request.deviceId,
            "status" to ListingStatus.ACTIVE.key,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun cargoToUpdateMap(request: CargoRequest): Map<String, Any> {
        val firestoreCargoType = if (request.cargoType == CargoType.OTHER) {
            CargoType.GENERAL.key
        } else {
            request.cargoType.key
        }
        val encodedDescAr = if (request.cargoType == CargoType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, request.customCargoType, request.cargoDescriptionAr)
        } else {
            InputSanitizer.sanitizeMultiline(request.cargoDescriptionAr, 1000)
        }
        val encodedDescFr = if (request.cargoType == CargoType.OTHER) {
            encodeTextWithCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, request.customCargoType, request.cargoDescriptionFr)
        } else {
            InputSanitizer.sanitizeMultiline(request.cargoDescriptionFr, 1000)
        }
        val raw = mutableMapOf<String, Any>(
            "pickupCity" to cityToMap(request.pickupCity),
            "destinationCity" to cityToMap(request.destinationCity),
            "cargoType" to firestoreCargoType,
            "cargoDescriptionAr" to encodedDescAr,
            "cargoDescriptionFr" to encodedDescFr,
            "weightValue" to request.weightValue,
            "weightUnit" to request.weightUnit.key,
            "dimensionsOrVolume" to InputSanitizer.sanitizeSingleLine(request.dimensionsOrVolume, 200),
            "preferredPickupDateIso" to request.preferredPickupDateIso,
            "preferredDeliveryDateIso" to request.preferredDeliveryDateIso,
            "priceNegotiable" to request.isPriceNegotiable,
            "ownerName" to InputSanitizer.sanitizeSingleLine(request.ownerName, 100),
            "phoneNumber" to ListingValidator.normalizeMoroccanPhoneToE164(request.phoneNumber),
            "status" to request.status.key,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        raw["budgetMad"] = request.budgetMad ?: FieldValue.delete()
        val cleanCompany = request.companyName?.let { InputSanitizer.sanitizeSingleLine(it, 120) }
            ?.takeIf { it.isNotBlank() }
        raw["companyName"] = cleanCompany ?: FieldValue.delete()
        return raw
    }

    fun docToCargoRequest(doc: DocumentSnapshot): CargoRequest? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val pickupCity = mapToCity(data["pickupCity"]) ?: return null
        val destCity = mapToCity(data["destinationCity"]) ?: return null
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        val rawDescAr = data["cargoDescriptionAr"] as? String ?: ""
        val rawDescFr = data["cargoDescriptionFr"] as? String ?: ""
        val (customAr, cleanDescAr) = extractCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, rawDescAr)
        val (customFr, cleanDescFr) = extractCustomPrefix(CUSTOM_CARGO_TYPE_PREFIX, rawDescFr)
        val rawType = CargoType.fromKey(data["cargoType"] as? String)
        val hasCustomMarker = customAr != null || customFr != null
        val resolvedType = if (hasCustomMarker) CargoType.OTHER else rawType
        val resolvedCustomType = if (resolvedType == CargoType.OTHER) {
            (customAr ?: customFr ?: "").trim()
        } else {
            ""
        }
        return CargoRequest(
            id = doc.id,
            ownerId = data["ownerId"] as? String ?: "",
            pickupCity = pickupCity,
            destinationCity = destCity,
            cargoType = resolvedType,
            cargoDescriptionAr = cleanDescAr,
            cargoDescriptionFr = cleanDescFr,
            weightValue = (data["weightValue"] as? Number)?.toDouble() ?: 1.0,
            weightUnit = WeightUnit.fromKey(data["weightUnit"] as? String),
            dimensionsOrVolume = data["dimensionsOrVolume"] as? String ?: "",
            preferredPickupDateIso = data["preferredPickupDateIso"] as? String ?: "",
            preferredDeliveryDateIso = data["preferredDeliveryDateIso"] as? String ?: "",
            budgetMad = (data["budgetMad"] as? Number)?.toInt(),
            isPriceNegotiable = data["priceNegotiable"] as? Boolean ?: true,
            ownerName = data["ownerName"] as? String ?: "",
            companyName = data["companyName"] as? String,
            phoneNumber = data["phoneNumber"] as? String ?: "",
            isSample = false,
            status = ListingStatus.fromKey(data["status"] as? String),
            createdAtMillis = createdMillis,
            customCargoType = resolvedCustomType,
            verified = data["verified"] as? Boolean ?: false,
            reportCount = (data["reportCount"] as? Number)?.toInt() ?: 0,
            deviceId = data["deviceId"] as? String ?: ""
        )
    }

    fun notificationToCreateMap(item: AppNotificationItem): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "type" to item.type.name,
            "titleAr" to InputSanitizer.sanitizeSingleLine(item.titleAr, 160),
            "titleFr" to InputSanitizer.sanitizeSingleLine(item.titleFr, 160),
            "bodyAr" to InputSanitizer.sanitizeMultiline(item.bodyAr, 500),
            "bodyFr" to InputSanitizer.sanitizeMultiline(item.bodyFr, 500),
            "relatedListingId" to item.relatedListingId?.takeIf { it.isNotBlank() }?.take(128),
            "relatedCategory" to item.relatedCategory?.key,
            "read" to item.isRead,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    fun docToNotification(doc: DocumentSnapshot): AppNotificationItem? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val type = NotificationType.entries.firstOrNull { it.name == data["type"] as? String }
            ?: NotificationType.ACCOUNT_NOTICE
        val cat = (data["relatedCategory"] as? String)?.let { key ->
            ListingCategory.entries.firstOrNull { it.key == key }
        }
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        return AppNotificationItem(
            id = doc.id,
            type = type,
            titleAr = data["titleAr"] as? String ?: "",
            titleFr = data["titleFr"] as? String ?: "",
            bodyAr = data["bodyAr"] as? String ?: "",
            bodyFr = data["bodyFr"] as? String ?: "",
            relatedListingId = data["relatedListingId"] as? String,
            relatedCategory = cat,
            timestampMillis = createdMillis,
            isRead = data["read"] as? Boolean ?: false
        )
    }

    fun reportToCreateMap(report: ListingReport, uid: String): Map<String, Any> {
        return mapOf(
            "listingId" to report.listingId,
            "category" to report.category.key,
            "reporterId" to uid,
            "deviceId" to report.deviceId,
            "reason" to report.reason.key,
            "notes" to InputSanitizer.sanitizeMultiline(report.notes, 600),
            "status" to "pending",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToReport(doc: DocumentSnapshot): ListingReport? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val cat = ListingCategory.entries.firstOrNull { it.key == data["category"] as? String }
            ?: ListingCategory.TRUCK
        val reason = ReportReason.entries.firstOrNull { it.key == data["reason"] as? String }
            ?: ReportReason.MISLEADING
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        return ListingReport(
            id = doc.id,
            listingId = data["listingId"] as? String ?: "",
            category = cat,
            reporterId = data["reporterId"] as? String ?: "",
            reason = reason,
            notes = data["notes"] as? String ?: "",
            createdAtMillis = createdMillis,
            deviceId = data["deviceId"] as? String ?: ""
        )
    }

    fun reviewToCreateMap(review: TransportReview, uid: String, authorName: String): Map<String, Any> {
        return mapOf(
            "targetUserId" to review.targetUserId,
            "targetRole" to review.targetRole.name,
            "authorId" to uid,
            "authorName" to InputSanitizer.sanitizeSingleLine(authorName, 100).ifBlank { "RetourCargo User" },
            "listingId" to review.listingId,
            "rating" to review.rating.coerceIn(1, 5),
            "comment" to InputSanitizer.sanitizeMultiline(review.comment, 600),
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun docToReview(doc: DocumentSnapshot): TransportReview? {
        val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val targetRole = UserRole.entries.firstOrNull { it.name == data["targetRole"] as? String }
            ?: UserRole.DRIVER
        val createdMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time
            ?: System.currentTimeMillis()
        return TransportReview(
            id = doc.id,
            targetUserId = data["targetUserId"] as? String ?: "",
            targetRole = targetRole,
            authorId = data["authorId"] as? String ?: "",
            authorName = data["authorName"] as? String ?: "",
            listingId = data["listingId"] as? String ?: "",
            rating = (data["rating"] as? Number)?.toInt()?.coerceIn(1, 5) ?: 5,
            comment = data["comment"] as? String ?: "",
            createdAtMillis = createdMillis
        )
    }
}
