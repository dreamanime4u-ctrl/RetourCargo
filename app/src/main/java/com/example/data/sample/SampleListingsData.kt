package com.example.data.sample

import com.example.data.model.CargoRequest
import com.example.data.model.CargoType
import com.example.data.model.ListingStatus
import com.example.data.model.TruckListing
import com.example.data.model.TruckType
import com.example.data.model.WeightUnit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object SampleListingsData {

    fun dateOffsetIso(daysFromToday: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
    }

    private fun city(id: String) = MoroccanCitiesData.findById(id)!!

    fun initialTruckListings(): List<TruckListing> {
        val now = System.currentTimeMillis()
        return listOf(
            TruckListing(
                id = "sample_truck_1",
                ownerId = "sample_driver_1",
                departureCity = city("agadir"),
                destinationCity = city("casablanca"),
                travelDateIso = dateOffsetIso(0),
                truckType = TruckType.REFRIGERATED,
                availableCapacityTons = 18.0,
                acceptedCargoTypes = setOf(CargoType.AGRICULTURAL, CargoType.FOOD_PRODUCTS, CargoType.PALLETS),
                availableSpaceDescription = "34 m³ • 20 طبليات / 20 palettes",
                askingPriceMad = 4200,
                isPriceNegotiable = true,
                additionalInfoAr = "شاحنة مبردة مجهزة بدرجة حرارة مراقبة للخضر والفواكه والمواد الغذائية.",
                additionalInfoFr = "Camion frigorifique à température contrôlée pour produits agricoles et alimentaires.",
                driverName = "رشيد بنعلي / Rachid Benali",
                companyName = "Atlas Frigo Express (Demo)",
                phoneNumber = "+212 600-000101",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 3_600_000L
            ),
            TruckListing(
                id = "sample_truck_2",
                ownerId = "sample_driver_2",
                departureCity = city("casablanca"),
                destinationCity = city("tangier"),
                travelDateIso = dateOffsetIso(0),
                truckType = TruckType.SEMI_TRAILER,
                availableCapacityTons = 26.0,
                acceptedCargoTypes = setOf(CargoType.PALLETS, CargoType.TEXTILES, CargoType.INDUSTRIAL, CargoType.GENERAL),
                availableSpaceDescription = "13.6m • مقطورة كاملة / Remorque complète",
                askingPriceMad = 3400,
                isPriceNegotiable = false,
                additionalInfoAr = "انطلاق منتظم نحو المنطقة الحرة بطنجة وميناء طنجة المتوسط.",
                additionalInfoFr = "Départ régulier vers la zone franche de Tanger et Tanger Med.",
                driverName = "كريم التازي / Karim Tazi",
                companyName = "Nord Corridor Transport (Demo)",
                phoneNumber = "+212 600-000102",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 7_200_000L
            ),
            TruckListing(
                id = "sample_truck_3",
                ownerId = "sample_driver_3",
                departureCity = city("marrakech"),
                destinationCity = city("casablanca"),
                travelDateIso = dateOffsetIso(1),
                truckType = TruckType.LARGE_TRUCK,
                availableCapacityTons = 14.0,
                acceptedCargoTypes = setOf(CargoType.FURNITURE, CargoType.CONSTRUCTION, CargoType.PALLETS, CargoType.GENERAL),
                availableSpaceDescription = "28 m³ • 16 طبليات / 16 palettes",
                askingPriceMad = 2300,
                isPriceNegotiable = true,
                additionalInfoAr = "رحلة عودة متاحة غداً صباحاً مع إمكانية التحميل الجزئي.",
                additionalInfoFr = "Trajet retour disponible demain matin, chargement partiel accepté.",
                driverName = "يوسف المراكشي / Youssef El Marrakchi",
                companyName = null,
                phoneNumber = "+212 600-000103",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 10_800_000L
            ),
            TruckListing(
                id = "sample_truck_4",
                ownerId = "sample_driver_4",
                departureCity = city("oujda"),
                destinationCity = city("rabat"),
                travelDateIso = dateOffsetIso(1),
                truckType = TruckType.MEDIUM_TRUCK,
                availableCapacityTons = 8.5,
                acceptedCargoTypes = setOf(CargoType.FOOD_PRODUCTS, CargoType.FURNITURE, CargoType.GENERAL),
                availableSpaceDescription = "22 m³ • صندوق مغلق / Fourgon fermé",
                askingPriceMad = 3900,
                isPriceNegotiable = true,
                additionalInfoAr = "نقل آمن للبضائع المغلفة والأجهزة المنزلية نحو الرباط وسلا.",
                additionalInfoFr = "Transport sécurisé pour colis fermés et électroménager vers Rabat-Salé.",
                driverName = "محمد الوجدي / Mohammed Oujdi",
                companyName = "Oriental Cargo (Demo)",
                phoneNumber = "+212 600-000104",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 14_400_000L
            ),
            TruckListing(
                id = "sample_truck_5",
                ownerId = "sample_driver_5",
                departureCity = city("tangier"),
                destinationCity = city("agadir"),
                travelDateIso = dateOffsetIso(2),
                truckType = TruckType.FLATBED,
                availableCapacityTons = 22.0,
                acceptedCargoTypes = setOf(CargoType.CONSTRUCTION, CargoType.INDUSTRIAL),
                availableSpaceDescription = "12.5m × 2.45m • سطح مفتوح / Plateau",
                askingPriceMad = null,
                isPriceNegotiable = true,
                additionalInfoAr = "شاحنة مسطحة لنقل الحديد ومعدات البناء والآليات الثقيلة.",
                additionalInfoFr = "Camion plateau pour acier, matériaux de construction et équipements lourds.",
                driverName = "حسن الشاون / Hassan Chaouen",
                companyName = "Trans Détroit (Demo)",
                phoneNumber = "+212 600-000105",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 18_000_000L
            ),
            TruckListing(
                id = "sample_truck_6",
                ownerId = "sample_driver_6",
                departureCity = city("fes"),
                destinationCity = city("marrakech"),
                travelDateIso = dateOffsetIso(0),
                truckType = TruckType.SMALL_DELIVERY,
                availableCapacityTons = 3.5,
                acceptedCargoTypes = setOf(CargoType.FURNITURE, CargoType.TEXTILES, CargoType.GENERAL),
                availableSpaceDescription = "12 m³ • خدمة سريعة / Express",
                askingPriceMad = 1850,
                isPriceNegotiable = true,
                additionalInfoAr = "شاحنة صغيرة مرنة للوصول إلى وسط المدينة والأحياء الضيقة.",
                additionalInfoFr = "Petit utilitaire agile pour accès facile en centre-ville.",
                driverName = "عمر الفاسي / Omar Fassi",
                companyName = null,
                phoneNumber = "+212 600-000106",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 21_600_000L
            ),
            TruckListing(
                id = "sample_truck_7",
                ownerId = "sample_driver_7",
                departureCity = city("laayoune"),
                destinationCity = city("agadir"),
                travelDateIso = dateOffsetIso(2),
                truckType = TruckType.OTHER,
                availableCapacityTons = 24.0,
                acceptedCargoTypes = setOf(CargoType.CONSTRUCTION, CargoType.GENERAL),
                availableSpaceDescription = "26 m³ • مقطورة أقاليم الجنوب",
                askingPriceMad = 5100,
                isPriceNegotiable = false,
                additionalInfoAr = "نقل منتظم على محور العيون - أكادير.",
                additionalInfoFr = "Liaison régulière sur l'axe Laâyoune - Agadir.",
                driverName = "سعيد الصحراوي / Said Sahraoui",
                companyName = "Sud Logistique (Demo)",
                phoneNumber = "+212 600-000107",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 25_200_000L
            )
        )
    }

    fun initialCargoRequests(): List<CargoRequest> {
        val now = System.currentTimeMillis()
        return listOf(
            CargoRequest(
                id = "sample_cargo_1",
                ownerId = "sample_shipper_1",
                pickupCity = city("agadir"),
                destinationCity = city("casablanca"),
                cargoType = CargoType.AGRICULTURAL,
                cargoDescriptionAr = "بواكر فلاحية معبأة في صناديق بلاستيكية على طبليات قياسية.",
                cargoDescriptionFr = "Primeurs agricoles conditionnées en caisses sur palettes standard.",
                weightValue = 15.0,
                weightUnit = WeightUnit.TONS,
                dimensionsOrVolume = "20 طبليات / 20 palettes (32 m³)",
                preferredPickupDateIso = dateOffsetIso(0),
                preferredDeliveryDateIso = dateOffsetIso(1),
                budgetMad = 4000,
                isPriceNegotiable = true,
                ownerName = "تعاونية سوس / Coopérative Souss",
                companyName = "Souss Primeurs (Demo)",
                phoneNumber = "+212 600-000108",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 2_400_000L
            ),
            CargoRequest(
                id = "sample_cargo_2",
                ownerId = "sample_shipper_2",
                pickupCity = city("casablanca"),
                destinationCity = city("tangier"),
                cargoType = CargoType.TEXTILES,
                cargoDescriptionAr = "أثواب ومنتجات نسيج مغلفة وموجهة للتصدير.",
                cargoDescriptionFr = "Ballots et cartons de textile emballés prêts à l'expédition.",
                weightValue = 12.0,
                weightUnit = WeightUnit.TONS,
                dimensionsOrVolume = "16 طبليات / 16 palettes (28 m³)",
                preferredPickupDateIso = dateOffsetIso(0),
                preferredDeliveryDateIso = dateOffsetIso(0),
                budgetMad = 3200,
                isPriceNegotiable = false,
                ownerName = "سلمى الإدريسي / Salma Idrissi",
                companyName = "Maghreb Textile (Demo)",
                phoneNumber = "+212 600-000109",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 5_400_000L
            ),
            CargoRequest(
                id = "sample_cargo_3",
                ownerId = "sample_shipper_3",
                pickupCity = city("casablanca"),
                destinationCity = city("marrakech"),
                cargoType = CargoType.FURNITURE,
                cargoDescriptionAr = "أثاث مكتبي ومعدات تجهيز مغلفة بالكرتون والفقاعات الواقية.",
                cargoDescriptionFr = "Mobilier de bureau et équipements emballés sous film protecteur.",
                weightValue = 2800.0,
                weightUnit = WeightUnit.KG,
                dimensionsOrVolume = "4.2m × 2.1m × 2.0m (17 m³)",
                preferredPickupDateIso = dateOffsetIso(1),
                preferredDeliveryDateIso = dateOffsetIso(1),
                budgetMad = 2100,
                isPriceNegotiable = true,
                ownerName = "نادية العلمي / Nadia Alami",
                companyName = "Dar Deco (Demo)",
                phoneNumber = "+212 600-000110",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 9_000_000L
            ),
            CargoRequest(
                id = "sample_cargo_4",
                ownerId = "sample_shipper_4",
                pickupCity = city("beni_mellal"),
                destinationCity = city("rabat"),
                cargoType = CargoType.FOOD_PRODUCTS,
                cargoDescriptionAr = "منتجات غذائية جافة ومعلبات زيت الزيتون.",
                cargoDescriptionFr = "Produits alimentaires secs et bidons d'huile d'olive conditionnés.",
                weightValue = 9.0,
                weightUnit = WeightUnit.TONS,
                dimensionsOrVolume = "12 طبليات / 12 palettes",
                preferredPickupDateIso = dateOffsetIso(1),
                preferredDeliveryDateIso = dateOffsetIso(2),
                budgetMad = null,
                isPriceNegotiable = true,
                ownerName = "إدريس الوردي / Driss Ouardi",
                companyName = "Tadla Agro (Demo)",
                phoneNumber = "+212 600-000111",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 12_600_000L
            ),
            CargoRequest(
                id = "sample_cargo_5",
                ownerId = "sample_shipper_5",
                pickupCity = city("tangier"),
                destinationCity = city("agadir"),
                cargoType = CargoType.CONSTRUCTION,
                cargoDescriptionAr = "هياكل معدنية وقضبان حديدية لمشروع بناء.",
                cargoDescriptionFr = "Charpente métallique et barres d'acier pour chantier.",
                weightValue = 19.5,
                weightUnit = WeightUnit.TONS,
                dimensionsOrVolume = "12m × 2.4m",
                preferredPickupDateIso = dateOffsetIso(2),
                preferredDeliveryDateIso = dateOffsetIso(3),
                budgetMad = 5500,
                isPriceNegotiable = true,
                ownerName = "طارق بنجلون / Tarik Benjelloun",
                companyName = "Bâtiment Maroc (Demo)",
                phoneNumber = "+212 600-000112",
                isSample = true,
                status = ListingStatus.ACTIVE,
                createdAtMillis = now - 16_200_000L
            )
        )
    }
}
