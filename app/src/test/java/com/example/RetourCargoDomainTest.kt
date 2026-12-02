package com.example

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
import com.example.data.model.CargoRequest
import com.example.data.model.ListingStatus
import com.example.data.model.TruckListing
import com.example.data.remote.FirestoreMappers
import com.example.domain.InputSanitizer
import com.example.domain.ListingValidator
import com.example.domain.SmartMatchingEngine
import com.example.domain.ValidationError
import com.example.ui.components.displayCargoType
import com.example.ui.components.displayTruckType
import com.example.ui.localization.stringsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun customTruckAndCargoTypeSearchUsesPartialCaseAndArabicNormalization() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val rabat = MoroccanCitiesData.findById("rabat")!!
        val truck = TruckListing(
            id = "custom_truck_search",
            departureCity = casa,
            destinationCity = rabat,
            travelDateIso = SampleListingsData.dateOffsetIso(0),
            truckType = TruckType.OTHER,
            availableCapacityTons = 10.0,
            acceptedCargoTypes = setOf(CargoType.GENERAL, CargoType.OTHER),
            customAcceptedCargoType = "Équipements médicaux spécialisés",
            availableSpaceDescription = "Plateau",
            askingPriceMad = null,
            driverName = "Test Driver",
            phoneNumber = "0612345678",
            customTruckType = "Camion frigorifique"
        )

        val customCargoOnTruckResults = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = listOf(truck),
            filter = SearchFilter(
                cargoType = CargoType.OTHER,
                customCargoTypeQuery = "MEDICAUX"
            )
        )
        assertEquals(1, customCargoOnTruckResults.size)

        val arabicCargoOnTruckResults = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = listOf(truck.copy(customAcceptedCargoType = "أجهزة طبية")),
            filter = SearchFilter(
                cargoType = CargoType.OTHER,
                customCargoTypeQuery = "اجهزه"
            )
        )
        assertEquals(1, arabicCargoOnTruckResults.size)

        val noCustomCargoOnTruckResults = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = listOf(truck),
            filter = SearchFilter(
                cargoType = CargoType.OTHER,
                customCargoTypeQuery = "خشب"
            )
        )
        assertTrue(noCustomCargoOnTruckResults.isEmpty())

        val truckResults = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = listOf(truck),
            filter = SearchFilter(
                truckType = TruckType.OTHER,
                customTruckTypeQuery = "FRIGOR"
            )
        )
        assertEquals(listOf("custom_truck_search"), truckResults.map { it.listing.id })

        val arabicTruck = truck.copy(customTruckType = "شاحنة مُبرّدة")
        val arabicResults = SmartMatchingEngine.filterAndScoreTrucks(
            trucks = listOf(arabicTruck),
            filter = SearchFilter(
                truckType = TruckType.OTHER,
                customTruckTypeQuery = "مبرده"
            )
        )
        assertEquals(1, arabicResults.size)

        val cargo = CargoRequest(
            id = "custom_cargo_search",
            pickupCity = casa,
            destinationCity = rabat,
            cargoType = CargoType.OTHER,
            cargoDescriptionAr = "أجهزة",
            cargoDescriptionFr = "Équipements",
            weightValue = 2.0,
            preferredPickupDateIso = SampleListingsData.dateOffsetIso(0),
            preferredDeliveryDateIso = SampleListingsData.dateOffsetIso(1),
            budgetMad = null,
            ownerName = "Test Owner",
            phoneNumber = "0612345678",
            customCargoType = "Matériel solaire"
        )
        val cargoResults = SmartMatchingEngine.filterAndScoreCargo(
            requests = listOf(cargo),
            filter = SearchFilter(
                mode = SearchMode.CARGO_REQUESTS,
                cargoType = CargoType.OTHER,
                customCargoTypeQuery = "SOLAIRE"
            )
        )
        assertEquals(listOf("custom_cargo_search"), cargoResults.map { it.request.id })

        val noCargoMatch = SmartMatchingEngine.filterAndScoreCargo(
            requests = listOf(cargo),
            filter = SearchFilter(
                mode = SearchMode.CARGO_REQUESTS,
                cargoType = CargoType.OTHER,
                customCargoTypeQuery = "automobile"
            )
        )
        assertTrue(noCargoMatch.isEmpty())
    }

    @Test
    fun validatorRejectsInvalidTruckCargoAndProfileInputs() {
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
            budgetText = (ListingValidator.MAX_PRICE_MAD + 1).toString(),
            isNegotiable = true,
            contactName = "Amine",
            phoneNumber = "+212 600-000199"
        )
        assertEquals(ValidationError.REQUIRED_CARGO_DESCRIPTION, cargoErrors["description"])
        assertEquals(ValidationError.DELIVERY_BEFORE_PICKUP, cargoErrors["deliveryDate"])
        assertEquals(ValidationError.INVALID_PRICE, cargoErrors["price"])

        val profileErrors = ListingValidator.validateProfileUpdate(
            fullName = " ",
            phoneNumber = "12",
            email = "invalid-email"
        )
        assertEquals(ValidationError.REQUIRED_NAME, profileErrors["name"])
        assertEquals(ValidationError.INVALID_PHONE, profileErrors["profilePhone"])
        assertEquals(ValidationError.INVALID_EMAIL, profileErrors["email"])
    }

    @Test
    fun inputSanitizerStripsControlCharsAndValidatesDocumentIds() {
        assertEquals("Casablanca Express", InputSanitizer.sanitizeSingleLine("  Casablanca\n\t Express\u0000  ", 40))
        assertEquals("+212 600-000199", InputSanitizer.sanitizePhone("  +212 600-000199!! "))
        assertTrue(InputSanitizer.isValidDocumentId("truck_abc-123_XYZ"))
        assertFalse(InputSanitizer.isValidDocumentId("../bad/id"))
        assertFalse(InputSanitizer.isValidDocumentId(""))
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

    @Test
    fun moroccanPhoneValidationNormalizationAndWhatsAppFormatting() {
        val validNumbers = listOf(
            "0612345678",
            "0712345678",
            "0522345678",
            "+212612345678",
            "+212 6 12 34 56 78",
            "+212-712-345678",
            "00212612345678",
            "00212 522 34 56 78"
        )
        validNumbers.forEach { phone ->
            assertTrue("Expected valid Moroccan phone: $phone", ListingValidator.isValidMoroccanPhone(phone))
        }

        val invalidNumbers = listOf(
            "",
            "123456789",
            "0812345678",
            "0412345678",
            "+33612345678",
            "+212812345678",
            "061234567",
            "06123456789"
        )
        invalidNumbers.forEach { phone ->
            assertFalse("Expected invalid Moroccan phone: $phone", ListingValidator.isValidMoroccanPhone(phone))
        }

        assertEquals("+212612345678", ListingValidator.normalizeMoroccanPhoneToE164("06 12 34 56 78"))
        assertEquals("+212712345678", ListingValidator.normalizeMoroccanPhoneToE164("00212 712-345678"))
        assertEquals("+212522345678", ListingValidator.normalizeMoroccanPhoneToE164("+212522345678"))

        assertEquals("212612345678", ListingValidator.toWhatsAppPhoneDigits("0612345678"))
        assertEquals("212712345678", ListingValidator.toWhatsAppPhoneDigits("+212 712-345678"))
        assertEquals("212522345678", ListingValidator.toWhatsAppPhoneDigits("00212522345678"))
        assertEquals("", ListingValidator.toWhatsAppPhoneDigits("123"))
    }

    @Test
    fun publishingTruckOrCargoRequiresNameAndValidMoroccanPhone() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val rabat = MoroccanCitiesData.findById("rabat")!!
        val today = SampleListingsData.dateOffsetIso(0)
        val tomorrow = SampleListingsData.dateOffsetIso(1)

        val validTruck = ListingValidator.validateTruckListing(
            departureCity = casa,
            destinationCity = rabat,
            travelDateIso = today,
            capacityText = "12",
            acceptedCargoTypes = setOf(CargoType.PALLETS),
            availableSpace = "Full trailer",
            priceText = "2500",
            isNegotiable = true,
            contactName = "Hassan Benali",
            phoneNumber = "0612345678"
        )
        assertTrue(validTruck.isEmpty())

        val missingContactCargo = ListingValidator.validateCargoRequest(
            pickupCity = casa,
            destinationCity = rabat,
            cargoDescription = "10 pallets of olive oil",
            weightText = "5",
            weightUnit = WeightUnit.TONS,
            pickupDateIso = today,
            deliveryDateIso = tomorrow,
            budgetText = "",
            isNegotiable = true,
            contactName = "  ",
            phoneNumber = "0812345678"
        )
        assertEquals(ValidationError.REQUIRED_NAME, missingContactCargo["name"])
        assertEquals(ValidationError.INVALID_PHONE, missingContactCargo["phone"])
    }

    @Test
    fun otherTruckTypeAndOtherCargoTypeRequireCustomInputAndRoundTripCleanly() {
        val casa = MoroccanCitiesData.findById("casablanca")!!
        val rabat = MoroccanCitiesData.findById("rabat")!!
        val today = SampleListingsData.dateOffsetIso(0)
        val tomorrow = SampleListingsData.dateOffsetIso(1)

        // Blank custom truck type fails when TruckType.OTHER is selected
        val missingCustomTruck = ListingValidator.validateTruckListing(
            departureCity = casa,
            destinationCity = rabat,
            travelDateIso = today,
            capacityText = "8",
            acceptedCargoTypes = setOf(CargoType.GENERAL),
            availableSpace = "Half trailer",
            priceText = "2000",
            isNegotiable = true,
            contactName = "Youssef",
            phoneNumber = "0612345678",
            truckType = TruckType.OTHER,
            customTruckType = "   "
        )
        assertEquals(ValidationError.REQUIRED_CUSTOM_TRUCK_TYPE, missingCustomTruck["customTruckType"])

        val validCustomTruck = ListingValidator.validateTruckListing(
            departureCity = casa,
            destinationCity = rabat,
            travelDateIso = today,
            capacityText = "8",
            acceptedCargoTypes = setOf(CargoType.GENERAL, CargoType.OTHER),
            availableSpace = "Half trailer",
            priceText = "2000",
            isNegotiable = true,
            contactName = "Youssef",
            phoneNumber = "0612345678",
            truckType = TruckType.OTHER,
            customTruckType = "Plateau porte-engins",
            customAcceptedCargoType = "Équipement médical"
        )
        assertTrue(validCustomTruck.isEmpty())

        // Blank custom cargo type fails when CargoType.OTHER is selected
        val missingCustomCargo = ListingValidator.validateCargoRequest(
            pickupCity = casa,
            destinationCity = rabat,
            cargoDescription = "Medical lab equipment",
            weightText = "2.5",
            weightUnit = WeightUnit.TONS,
            pickupDateIso = today,
            deliveryDateIso = tomorrow,
            budgetText = "",
            isNegotiable = true,
            contactName = "Salma",
            phoneNumber = "0612345678",
            cargoType = CargoType.OTHER,
            customCargoType = ""
        )
        assertEquals(ValidationError.REQUIRED_CUSTOM_CARGO_TYPE, missingCustomCargo["customCargoType"])

        val validCustomCargo = ListingValidator.validateCargoRequest(
            pickupCity = casa,
            destinationCity = rabat,
            cargoDescription = "Medical lab equipment",
            weightText = "2.5",
            weightUnit = WeightUnit.TONS,
            pickupDateIso = today,
            deliveryDateIso = tomorrow,
            budgetText = "",
            isNegotiable = true,
            contactName = "Salma",
            phoneNumber = "0612345678",
            cargoType = CargoType.OTHER,
            customCargoType = "Équipement médical fragile"
        )
        assertTrue(validCustomCargo.isEmpty())

        // Firestore mapper encodes custom truck/cargo compatibly with firestore.rules
        val truck = TruckListing(
            id = "t_other",
            ownerId = "uid_1",
            departureCity = casa,
            destinationCity = rabat,
            travelDateIso = today,
            truckType = TruckType.OTHER,
            availableCapacityTons = 8.0,
            acceptedCargoTypes = setOf(CargoType.OTHER),
            availableSpaceDescription = "Full bed",
            askingPriceMad = 2200,
            isPriceNegotiable = true,
            additionalInfoAr = "ملاحظات إضافية",
            additionalInfoFr = "Notes supplémentaires",
            driverName = "Youssef",
            companyName = null,
            phoneNumber = "0612345678",
            status = ListingStatus.ACTIVE,
            customTruckType = "Porte-engins"
        )
        val truckMap = FirestoreMappers.truckToCreateMap(truck, "uid_1")
        assertEquals("other", truckMap["truckType"])
        val encodedInfoFr = truckMap["additionalInfoFr"] as String
        assertTrue(encodedInfoFr.length <= 1000)
        val (decodedTruckType, decodedNotesFr) = FirestoreMappers.extractCustomPrefix("[[custom_truck_type:", encodedInfoFr)
        assertEquals("Porte-engins", decodedTruckType)
        assertEquals("Notes supplémentaires", decodedNotesFr)

        val cargo = CargoRequest(
            id = "c_other",
            ownerId = "uid_2",
            pickupCity = casa,
            destinationCity = rabat,
            cargoType = CargoType.OTHER,
            cargoDescriptionAr = "أجهزة مخبرية",
            cargoDescriptionFr = "Appareils de laboratoire",
            weightValue = 2.5,
            weightUnit = WeightUnit.TONS,
            dimensionsOrVolume = "2x2m",
            preferredPickupDateIso = today,
            preferredDeliveryDateIso = tomorrow,
            budgetMad = 1800,
            isPriceNegotiable = true,
            ownerName = "Salma",
            companyName = null,
            phoneNumber = "0612345678",
            status = ListingStatus.ACTIVE,
            customCargoType = "Matériel solaire"
        )
        val cargoMap = FirestoreMappers.cargoToCreateMap(cargo, "uid_2")
        // Maps to 'general' to stay compliant with firestore.rules enum allow-list
        assertEquals("general", cargoMap["cargoType"])
        val encodedDescAr = cargoMap["cargoDescriptionAr"] as String
        assertTrue(encodedDescAr.length in 1..1000)
        val (decodedCargoType, decodedDescAr) = FirestoreMappers.extractCustomPrefix("[[other_cargo_type:", encodedDescAr)
        assertEquals("Matériel solaire", decodedCargoType)
        assertEquals("أجهزة مخبرية", decodedDescAr)

        // Display helpers prioritize custom type text when OTHER is selected
        val ar = stringsFor(AppLanguage.ARABIC)
        val fr = stringsFor(AppLanguage.FRENCH)
        assertEquals("Porte-engins", truck.displayTruckType(fr))
        assertEquals("Matériel solaire", cargo.displayCargoType(ar))
        assertEquals(ar.truckTypeName(TruckType.REFRIGERATED), truck.copy(truckType = TruckType.REFRIGERATED, customTruckType = "").displayTruckType(ar))
        assertEquals(fr.cargoTypeName(CargoType.PALLETS), cargo.copy(cargoType = CargoType.PALLETS, customCargoType = "").displayCargoType(fr))
    }
}
