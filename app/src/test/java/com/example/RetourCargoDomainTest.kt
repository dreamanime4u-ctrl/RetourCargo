package com.example

import com.example.data.local.PasswordHasher
import com.example.data.model.AppLanguage
import com.example.data.model.CargoType
import com.example.data.model.DateFilterOption
import com.example.data.model.MatchQuality
import com.example.data.model.MoroccanCity
import com.example.data.model.SearchFilter
import com.example.data.model.SearchMode
import com.example.data.model.TruckType
import com.example.data.model.WeightUnit
import com.example.data.sample.MoroccanCitiesData
import com.example.data.sample.SampleListingsData
import com.example.domain.ListingValidator
import com.example.domain.SmartMatchingEngine
import com.example.domain.ValidationError
import com.example.ui.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetourCargoDomainTest {

    @Test
    fun exactOriginAndDestinationMatchIsPrioritizedFirst() {
        val trucks = SampleListingsData.initialTruckListings()
        val agadir = MoroccanCitiesData.findById("agadir")!!
        val casablanca = MoroccanCitiesData.findById("casablanca")!!

        val results = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = trucks,
            filter = SearchFilter(
                mode = SearchMode.TRUCKS,
                departureCity = agadir,
                destinationCity = casablanca
            )
        )

        assertTrue(results.isNotEmpty())
        assertEquals(MatchQuality.EXACT_MATCH, results.first().quality)
        assertEquals("agadir", results.first().listing.departureCity.id)
        assertEquals("casablanca", results.first().listing.destinationCity.id)
    }

    @Test
    fun smartMatchingRespectsCapacityCargoTypeAndReverseRoute() {
        val trucks = SampleListingsData.initialTruckListings()
        val cargo = SampleListingsData.initialCargoRequests()

        val agadirToCasaTruck = trucks.first { it.id == "sample_truck_1" }
        val matches = SmartMatchingEngine.findMatchingCargoForTruck(agadirToCasaTruck, cargo)

        assertTrue(matches.isNotEmpty())
        assertEquals("sample_cargo_1", matches.first().request.id)
        assertEquals(MatchQuality.EXACT_MATCH, matches.first().quality)
        assertTrue(matches.all { it.request.weightInTons <= agadirToCasaTruck.availableCapacityTons })
        assertTrue(matches.all { it.request.cargoType in agadirToCasaTruck.acceptedCargoTypes })

        val returnOpportunities = SmartMatchingEngine.findReturnTripOpportunities(trucks, cargo)
        assertTrue(returnOpportunities.any { it.listing.id == "sample_truck_3" })
    }

    @Test
    fun searchFilterSupportsPriceRangeAndFavorites() {
        val trucks = SampleListingsData.initialTruckListings()
        val results = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = trucks,
            filter = SearchFilter(
                mode = SearchMode.TRUCKS,
                minPriceMad = 2000,
                maxPriceMad = 3500
            )
        )
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { (it.listing.askingPriceMad ?: 0) in 2000..3500 })

        val favOnly = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = trucks,
            filter = SearchFilter(favoritesOnly = true),
            favoriteIds = setOf("sample_truck_2")
        )
        assertEquals(1, favOnly.size)
        assertEquals("sample_truck_2", favOnly.first().listing.id)
    }

    @Test
    fun validatorRejectsInvalidTruckAndCargoInputs() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val truckErrors = ListingValidator.validateTruckListing(
            departureCity = casa,
            destinationCity = casa,
            travelDateIso = SampleListingsData.dateOffsetIso(0),
            capacityText = "0",
            acceptedCargoTypes = emptySet(),
            availableSpace = "",
            priceText = "",
            isNegotiable = false,
            contactName = "",
            phoneNumber = "123"
        )

        assertEquals(ValidationError.SAME_DEPARTURE_AND_DESTINATION, truckErrors["destination"])
        assertEquals(ValidationError.INVALID_CAPACITY_TONS, truckErrors["capacity"])
        assertEquals(ValidationError.REQUIRED_ACCEPTED_CARGO_TYPES, truckErrors["acceptedCargo"])
        assertEquals(ValidationError.REQUIRED_AVAILABLE_SPACE, truckErrors["space"])
        assertEquals(ValidationError.INVALID_PRICE, truckErrors["price"])
        assertEquals(ValidationError.REQUIRED_NAME, truckErrors["name"])
        assertEquals(ValidationError.INVALID_PHONE, truckErrors["phone"])

        val rabat = MoroccanCitiesData.findById("rabat")!!
        val cargoErrors = ListingValidator.validateCargoRequest(
            pickupCity = casa,
            destinationCity = rabat,
            cargoDescription = "",
            weightText = "1500",
            weightUnit = WeightUnit.KG,
            pickupDateIso = "2026-11-26",
            deliveryDateIso = "2026-11-25",
            budgetText = "",
            isNegotiable = true,
            contactName = "Amine",
            phoneNumber = "+212 600-000199"
        )
        assertEquals(ValidationError.REQUIRED_CARGO_DESCRIPTION, cargoErrors["description"])
        assertEquals(ValidationError.DELIVERY_BEFORE_PICKUP, cargoErrors["deliveryDate"])
    }

    @Test
    fun moroccanCitiesContainRequestedCitiesAndSupportCustomExpansion() {
        val expectedIds = listOf(
            "casablanca", "rabat", "marrakech", "agadir", "tangier", "fes", "meknes",
            "oujda", "kenitra", "safi", "el_jadida", "beni_mellal", "khouribga",
            "settat", "laayoune", "dakhla", "tetouan", "nador", "taza",
            "essaouira", "ouarzazate", "errachidia", "chefchaouen", "azrou",
            "tiznit", "zagora", "tinghir", "boujdour", "sidi_ifni", "taounate"
        )
        expectedIds.forEach { id ->
            assertTrue("Missing city $id", MoroccanCitiesData.findById(id) != null)
        }
        val all = MoroccanCitiesData.allCities
        assertTrue(all.size >= 100)
        assertEquals(all.size, all.map { it.id }.distinct().size)
        assertEquals(all.size, all.map { it.nameAr }.distinct().size)
        assertEquals(all.size, all.map { it.nameFr.lowercase() }.distinct().size)

        val casa = MoroccanCitiesData.findById("casablanca")!!
        val destForCasa = MoroccanCitiesData.destinationOptionsFor(casa)
        assertEquals(all.size - 1, destForCasa.size)
        assertFalse(destForCasa.any { it.id == "casablanca" })

        val rabat = MoroccanCitiesData.findById("rabat")!!
        val destForRabat = MoroccanCitiesData.destinationOptionsFor(rabat)
        assertTrue(destForRabat.any { it.id == "casablanca" })
        assertFalse(destForRabat.any { it.id == "rabat" })

        val custom = MoroccanCity.custom("Tiznit")
        assertTrue(custom.isCustom)
        assertTrue(all.any { it.matchesQuery("الدار") })
        val casaMatchesAr = all.filter { it.matchesQuery("الدار البيضاء") }
        assertEquals(listOf("casablanca"), casaMatchesAr.map { it.id })
        val casaMatchesFr = all.filter { it.matchesQuery("Casablanca") }
        assertEquals(listOf("casablanca"), casaMatchesFr.map { it.id })
        assertTrue(destForCasa.none { it.matchesQuery("الدار البيضاء") })
        assertTrue(destForCasa.any { it.matchesQuery("مراكش") })
        assertTrue(destForCasa.any { it.matchesQuery("Marrakech") })
        assertEquals(all.size, all.filter { it.matchesQuery("") }.size)
        assertTrue(MoroccanCitiesData.findById("agadir")!!.matchesQuery("اكادير"))
        assertTrue(MoroccanCitiesData.findById("safi")!!.matchesQuery("اسفي"))
        assertTrue(MoroccanCitiesData.findById("fes")!!.matchesQuery("fes"))
        assertTrue(MoroccanCitiesData.findById("laayoune")!!.matchesQuery("laayoune"))
        assertTrue(MoroccanCitiesData.findById("beni_mellal")!!.matchesQuery("Beni Mellal"))
        assertTrue(MoroccanCitiesData.findById("casablanca")!!.matchesQuery("CASABLANCA"))
        assertFalse(all.first().matchesQuery("nonexistentcityxyz"))
    }

    @Test
    fun passwordHasherHashesAndVerifiesWithoutPlaintext() {
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPassword("Secret123", salt)
        assertNotEquals("Secret123", hash)
        assertTrue(PasswordHasher.verify("Secret123", salt, hash))
        assertFalse(PasswordHasher.verify("WrongPass", salt, hash))
    }

    @Test
    fun arabicAndFrenchTranslationsCoverAllEnumsAndBrandSlogan() {
        val ar = stringsFor(AppLanguage.ARABIC)
        val fr = stringsFor(AppLanguage.FRENCH)

        assertEquals("كل البضائع. كل الطرق.", ar.slogan)
        assertEquals("Toutes les marchandises. Toutes les routes.", fr.slogan)

        TruckType.entries.forEach { type ->
            assertTrue(ar.truckTypeName(type).isNotBlank())
            assertTrue(fr.truckTypeName(type).isNotBlank())
        }
        CargoType.entries.forEach { type ->
            assertTrue(ar.cargoTypeName(type).isNotBlank())
            assertTrue(fr.cargoTypeName(type).isNotBlank())
        }
        val todayMatches = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = SampleListingsData.initialTruckListings(),
            filter = SearchFilter(dateFilter = DateFilterOption.TODAY)
        )
        assertTrue(todayMatches.isNotEmpty())
    }
}
