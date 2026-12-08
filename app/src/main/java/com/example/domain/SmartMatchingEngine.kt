package com.example.domain

import com.example.data.model.CargoRequest
import com.example.data.model.DateFilterOption
import com.example.data.model.ListingStatus
import com.example.data.model.ListingExpiry
import com.example.data.model.MatchQuality
import com.example.data.model.MoroccanCity
import com.example.data.model.ScoredCargoMatch
import com.example.data.model.ScoredTruckMatch
import com.example.data.model.SearchFilter
import com.example.data.model.TruckListing
import com.example.data.sample.SampleListingsData
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object SmartMatchingEngine {

    private fun cityMatches(a: MoroccanCity, b: MoroccanCity?): Boolean {
        if (b == null) return false
        if (a.id == b.id) return true
        return a.nameFr.equals(b.nameFr, ignoreCase = true) || a.nameAr == b.nameAr
    }

    private fun normalizedTypeText(value: String): String {
        val decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
        return buildString(decomposed.length) {
            for (char in decomposed.lowercase(Locale.ROOT)) {
                when (char) {
                    'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                    'ى' -> append('ي')
                    'ة' -> append('ه')
                    'ؤ' -> append('و')
                    'ئ' -> append('ي')
                    '\u0640' -> Unit
                    else -> append(char)
                }
            }
        }
    }

    private fun containsTypeQuery(value: String, query: String): Boolean {
        if (query.isBlank()) return true
        return normalizedTypeText(value).contains(normalizedTypeText(query))
    }

    private fun resolveTargetDate(filter: SearchFilter): String? = when (filter.dateFilter) {
        DateFilterOption.ANY -> null
        DateFilterOption.TODAY -> SampleListingsData.dateOffsetIso(0)
        DateFilterOption.TOMORROW -> SampleListingsData.dateOffsetIso(1)
        DateFilterOption.SPECIFIC -> filter.specificDateIso
    }

    private fun dateDiffDays(isoA: String, isoB: String): Long? {
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val dA = fmt.parse(isoA)?.time ?: return null
            val dB = fmt.parse(isoB)?.time ?: return null
            abs(dA - dB) / 86_400_000L
        }.getOrNull()
    }

    fun filterAndScoreTrucks(
        trucks: List<TruckListing>,
        filter: SearchFilter,
        favoriteIds: Set<String> = emptySet(),
        blockedIds: Set<String> = emptySet()
    ): List<ScoredTruckMatch> {
        val targetDate = resolveTargetDate(filter)

        return trucks
            .filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isTruckDateActive(it.travelDateIso) && it.id !in blockedIds }
            .filter { !filter.favoritesOnly || it.id in favoriteIds }
            .filter { truck ->
                val depFilter = filter.departureCity
                val destFilter = filter.destinationCity

                val exactOrigin = cityMatches(truck.departureCity, depFilter)
                val exactDest = cityMatches(truck.destinationCity, destFilter)
                val reverseReturn = depFilter != null && destFilter != null &&
                    cityMatches(truck.departureCity, destFilter) &&
                    cityMatches(truck.destinationCity, depFilter)

                val matchesRoute = when {
                    depFilter != null && destFilter != null ->
                        (exactOrigin && exactDest) || (filter.includeReverseReturn && reverseReturn)
                    depFilter != null -> exactOrigin
                    destFilter != null -> exactDest
                    else -> true
                }

                val matchesDate = targetDate == null || truck.travelDateIso == targetDate
                val matchesType = filter.truckType == null || truck.truckType == filter.truckType
                val matchesCustomTruckType = filter.truckType != com.example.data.model.TruckType.OTHER ||
                    containsTypeQuery(truck.customTruckType, filter.customTruckTypeQuery)
                val matchesCargoType = filter.cargoType == null || filter.cargoType in truck.acceptedCargoTypes
                val matchesCapacity = filter.minCapacityTons == null ||
                    truck.availableCapacityTons >= filter.minCapacityTons
                val matchesPrice = checkPriceRange(truck.askingPriceMad, filter.minPriceMad, filter.maxPriceMad)

                matchesRoute && matchesDate && matchesType && matchesCustomTruckType &&
                    matchesCargoType && matchesCapacity && matchesPrice
            }
            .map { truck ->
                val depFilter = filter.departureCity
                val destFilter = filter.destinationCity
                val exactOrigin = cityMatches(truck.departureCity, depFilter)
                val exactDest = cityMatches(truck.destinationCity, destFilter)
                val reverseReturn = depFilter != null && destFilter != null &&
                    cityMatches(truck.departureCity, destFilter) &&
                    cityMatches(truck.destinationCity, depFilter)

                val quality = when {
                    depFilter != null && destFilter != null && exactOrigin && exactDest -> MatchQuality.EXACT_MATCH
                    reverseReturn -> MatchQuality.REVERSE_ROUTE_MATCH
                    exactOrigin || exactDest -> MatchQuality.PARTIAL_MATCH
                    else -> MatchQuality.GENERAL
                }

                var score = when (quality) {
                    MatchQuality.EXACT_MATCH -> 100
                    MatchQuality.REVERSE_ROUTE_MATCH -> 72
                    MatchQuality.PARTIAL_MATCH -> 55
                    MatchQuality.GENERAL -> 25
                }
                if (targetDate != null && truck.travelDateIso == targetDate) score += 20
                if (filter.truckType != null && truck.truckType == filter.truckType) score += 10
                if (filter.cargoType != null && filter.cargoType in truck.acceptedCargoTypes) score += 10

                ScoredTruckMatch(truck, score, quality)
            }
            .sortedWith(compareByDescending<ScoredTruckMatch> { it.score }.thenByDescending { it.listing.createdAtMillis })
    }

    fun filterAndScoreCargo(
        requests: List<CargoRequest>,
        filter: SearchFilter,
        favoriteIds: Set<String> = emptySet(),
        blockedIds: Set<String> = emptySet()
    ): List<ScoredCargoMatch> {
        val targetDate = resolveTargetDate(filter)

        return requests
            .filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isCargoPickupDateActive(it.preferredPickupDateIso) && it.id !in blockedIds }
            .filter { !filter.favoritesOnly || it.id in favoriteIds }
            .filter { cargo ->
                val depFilter = filter.departureCity
                val destFilter = filter.destinationCity

                val exactOrigin = cityMatches(cargo.pickupCity, depFilter)
                val exactDest = cityMatches(cargo.destinationCity, destFilter)
                val reverseReturn = depFilter != null && destFilter != null &&
                    cityMatches(cargo.pickupCity, destFilter) &&
                    cityMatches(cargo.destinationCity, depFilter)

                val matchesRoute = when {
                    depFilter != null && destFilter != null ->
                        (exactOrigin && exactDest) || (filter.includeReverseReturn && reverseReturn)
                    depFilter != null -> exactOrigin
                    destFilter != null -> exactDest
                    else -> true
                }

                val matchesDate = targetDate == null || cargo.preferredPickupDateIso == targetDate
                val matchesCargoType = filter.cargoType == null || cargo.cargoType == filter.cargoType
                val matchesCustomCargoType = filter.cargoType != com.example.data.model.CargoType.OTHER ||
                    containsTypeQuery(cargo.customCargoType, filter.customCargoTypeQuery)
                val matchesWeight = filter.maxWeightTons == null || cargo.weightInTons <= filter.maxWeightTons
                val matchesPrice = checkPriceRange(cargo.budgetMad, filter.minPriceMad, filter.maxPriceMad)

                matchesRoute && matchesDate && matchesCargoType && matchesCustomCargoType &&
                    matchesWeight && matchesPrice
            }
            .map { cargo ->
                val depFilter = filter.departureCity
                val destFilter = filter.destinationCity
                val exactOrigin = cityMatches(cargo.pickupCity, depFilter)
                val exactDest = cityMatches(cargo.destinationCity, destFilter)
                val reverseReturn = depFilter != null && destFilter != null &&
                    cityMatches(cargo.pickupCity, destFilter) &&
                    cityMatches(cargo.destinationCity, depFilter)

                val quality = when {
                    depFilter != null && destFilter != null && exactOrigin && exactDest -> MatchQuality.EXACT_MATCH
                    reverseReturn -> MatchQuality.REVERSE_ROUTE_MATCH
                    exactOrigin || exactDest -> MatchQuality.PARTIAL_MATCH
                    else -> MatchQuality.GENERAL
                }

                var score = when (quality) {
                    MatchQuality.EXACT_MATCH -> 100
                    MatchQuality.REVERSE_ROUTE_MATCH -> 72
                    MatchQuality.PARTIAL_MATCH -> 55
                    MatchQuality.GENERAL -> 25
                }
                if (targetDate != null && cargo.preferredPickupDateIso == targetDate) score += 20
                if (filter.cargoType != null && cargo.cargoType == filter.cargoType) score += 10

                ScoredCargoMatch(cargo, score, quality)
            }
            .sortedWith(compareByDescending<ScoredCargoMatch> { it.score }.thenByDescending { it.request.createdAtMillis })
    }

    private fun checkPriceRange(price: Int?, minPrice: Int?, maxPrice: Int?): Boolean {
        if (minPrice == null && maxPrice == null) return true
        if (price == null) return false
        if (minPrice != null && price < minPrice) return false
        if (maxPrice != null && price > maxPrice) return false
        return true
    }

    /**
     * Connects a truck offer with suitable cargo requests:
     * - Truck capacity >= cargo weight (tons)
     * - Cargo type accepted by truck
     * - Route exact match, reverse-route return match, or partial origin/destination match
     * - Date compatibility scored
     */
    fun findMatchingCargoForTruck(
        truck: TruckListing,
        allCargo: List<CargoRequest>,
        blockedIds: Set<String> = emptySet()
    ): List<ScoredCargoMatch> {
        if (!ListingExpiry.isTruckDateActive(truck.travelDateIso)) return emptyList()
        return allCargo
            .filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isCargoPickupDateActive(it.preferredPickupDateIso) && it.id != truck.id && it.id !in blockedIds }
            .filter { it.weightInTons <= truck.availableCapacityTons }
            .filter { truck.acceptedCargoTypes.isEmpty() || it.cargoType in truck.acceptedCargoTypes }
            .mapNotNull { cargo ->
                val exactOrigin = cityMatches(cargo.pickupCity, truck.departureCity)
                val exactDest = cityMatches(cargo.destinationCity, truck.destinationCity)
                val reverseReturn = cityMatches(cargo.pickupCity, truck.destinationCity) &&
                    cityMatches(cargo.destinationCity, truck.departureCity)
                val partial = exactOrigin || exactDest

                val quality = when {
                    exactOrigin && exactDest -> MatchQuality.EXACT_MATCH
                    reverseReturn -> MatchQuality.REVERSE_ROUTE_MATCH
                    partial -> MatchQuality.PARTIAL_MATCH
                    else -> return@mapNotNull null
                }

                val dayDiff = dateDiffDays(cargo.preferredPickupDateIso, truck.travelDateIso) ?: 7L
                var score = when (quality) {
                    MatchQuality.EXACT_MATCH -> 100
                    MatchQuality.REVERSE_ROUTE_MATCH -> 75
                    MatchQuality.PARTIAL_MATCH -> 45
                    MatchQuality.GENERAL -> 0
                }
                score += when {
                    dayDiff == 0L -> 20
                    dayDiff <= 2L -> 10
                    else -> 0
                }
                ScoredCargoMatch(cargo, score, quality)
            }
            .sortedByDescending { it.score }
    }

    /**
     * Connects a cargo request with suitable trucks:
     * - Truck capacity >= cargo weight
     * - Truck accepts cargo type
     * - Route exact, reverse-return, or partial match
     */
    fun findMatchingTrucksForCargo(
        cargo: CargoRequest,
        allTrucks: List<TruckListing>,
        blockedIds: Set<String> = emptySet()
    ): List<ScoredTruckMatch> {
        if (!ListingExpiry.isCargoPickupDateActive(cargo.preferredPickupDateIso)) return emptyList()
        return allTrucks
            .filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isTruckDateActive(it.travelDateIso) && it.id != cargo.id && it.id !in blockedIds }
            .filter { it.availableCapacityTons >= cargo.weightInTons }
            .filter { it.acceptedCargoTypes.isEmpty() || cargo.cargoType in it.acceptedCargoTypes }
            .mapNotNull { truck ->
                val exactOrigin = cityMatches(truck.departureCity, cargo.pickupCity)
                val exactDest = cityMatches(truck.destinationCity, cargo.destinationCity)
                val reverseReturn = cityMatches(truck.departureCity, cargo.destinationCity) &&
                    cityMatches(truck.destinationCity, cargo.pickupCity)
                val partial = exactOrigin || exactDest

                val quality = when {
                    exactOrigin && exactDest -> MatchQuality.EXACT_MATCH
                    reverseReturn -> MatchQuality.REVERSE_ROUTE_MATCH
                    partial -> MatchQuality.PARTIAL_MATCH
                    else -> return@mapNotNull null
                }

                val dayDiff = dateDiffDays(truck.travelDateIso, cargo.preferredPickupDateIso) ?: 7L
                var score = when (quality) {
                    MatchQuality.EXACT_MATCH -> 100
                    MatchQuality.REVERSE_ROUTE_MATCH -> 75
                    MatchQuality.PARTIAL_MATCH -> 45
                    MatchQuality.GENERAL -> 0
                }
                score += when {
                    dayDiff == 0L -> 20
                    dayDiff <= 2L -> 10
                    else -> 0
                }
                ScoredTruckMatch(truck, score, quality)
            }
            .sortedByDescending { it.score }
    }

    /**
     * Computes bidirectional return-trip pairs across active trucks and cargo requests.
     */
    fun findReturnTripOpportunities(
        trucks: List<TruckListing>,
        cargoRequests: List<CargoRequest>,
        blockedIds: Set<String> = emptySet()
    ): List<ScoredTruckMatch> {
        val activeCargo = cargoRequests.filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isCargoPickupDateActive(it.preferredPickupDateIso) && it.id !in blockedIds }
        return trucks
            .filter { it.status == ListingStatus.ACTIVE && ListingExpiry.isTruckDateActive(it.travelDateIso) && it.id !in blockedIds }
            .mapNotNull { truck ->
                val hasReverseCargo = activeCargo.any { cargo ->
                    cityMatches(cargo.pickupCity, truck.destinationCity) &&
                        cityMatches(cargo.destinationCity, truck.departureCity) &&
                        cargo.weightInTons <= truck.availableCapacityTons
                }
                val isReturnTagged = truck.additionalInfoFr.contains("retour", ignoreCase = true) ||
                    truck.additionalInfoAr.contains("عودة")
                if (hasReverseCargo || isReturnTagged) {
                    ScoredTruckMatch(truck, if (hasReverseCargo) 90 else 70, MatchQuality.REVERSE_ROUTE_MATCH)
                } else {
                    null
                }
            }
            .sortedByDescending { it.score }
    }
}
