package com.example.domain

import com.example.data.model.CargoType
import com.example.data.model.MoroccanCity
import com.example.data.model.WeightUnit

enum class ValidationError {
    REQUIRED_DEPARTURE_CITY,
    REQUIRED_DESTINATION_CITY,
    SAME_DEPARTURE_AND_DESTINATION,
    REQUIRED_DATE,
    DELIVERY_BEFORE_PICKUP,
    INVALID_CAPACITY_TONS,
    INVALID_WEIGHT,
    REQUIRED_CARGO_DESCRIPTION,
    REQUIRED_ACCEPTED_CARGO_TYPES,
    REQUIRED_AVAILABLE_SPACE,
    INVALID_PRICE,
    REQUIRED_NAME,
    INVALID_PHONE,
    INVALID_EMAIL,
    REQUIRED_CUSTOM_TRUCK_TYPE,
    REQUIRED_CUSTOM_CARGO_TYPE
}

object ListingValidator {

    const val MAX_PRICE_MAD = 1_000_000
    const val MAX_SPACE_LEN = 300
    const val MAX_DESCRIPTION_LEN = 1_000
    const val MAX_NAME_LEN = 100
    const val MAX_COMPANY_LEN = 120
    const val MAX_CUSTOM_TYPE_LEN = 100

    private val moroccanPhoneRegex = Regex("^(\\+212|00212|0)[5-7][0-9]{8}$")
    private val moroccanE164Regex = Regex("^\\+212[5-7][0-9]{8}$")

    fun compactPhone(raw: String): String {
        return raw.trim().replace(Regex("[\\s\\-.()]"), "")
    }

    fun isValidMoroccanPhone(raw: String): Boolean {
        val sanitized = InputSanitizer.sanitizePhone(raw)
        if (sanitized.isBlank() || sanitized.length > 25) return false
        val compacted = compactPhone(raw)
        return moroccanPhoneRegex.matches(compacted)
    }

    fun isValidMoroccanOrIntlPhone(raw: String): Boolean = isValidMoroccanPhone(raw)

    /** Strict local-format validation used by the current no-OTP publishing flow. */
    fun isValidPublishPhone(raw: String): Boolean {
        val phone = raw.trim()
        if (!Regex("^0[5-7]\\d{8}$").matches(phone)) return false
        val subscriber = phone.substring(2)
        if (subscriber.all { it == subscriber.first() }) return false
        val ascending = "12345678"
        val descending = "87654321"
        if (subscriber == ascending || subscriber == descending) return false
        return true
    }

    fun normalizeMoroccanPhoneToE164(raw: String): String {
        val compacted = compactPhone(raw)
        val e164 = when {
            compacted.startsWith("00212") -> "+212" + compacted.removePrefix("00212")
            compacted.startsWith("0") -> "+212" + compacted.removePrefix("0")
            compacted.startsWith("+212") -> compacted
            else -> compacted
        }
        return if (moroccanE164Regex.matches(e164)) {
            e164
        } else {
            InputSanitizer.sanitizePhone(raw)
        }
    }

    fun toWhatsAppPhoneDigits(raw: String): String {
        val e164 = normalizeMoroccanPhoneToE164(raw)
        if (moroccanE164Regex.matches(e164)) {
            return e164.removePrefix("+")
        }
        val digitsOnly = InputSanitizer.sanitizePhone(raw).filter { it.isDigit() }
        return if (digitsOnly.length in 10..15) digitsOnly else ""
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = InputSanitizer.sanitizeEmail(email)
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length in 5..160
    }

    fun validateTruckListing(
        departureCity: MoroccanCity?,
        destinationCity: MoroccanCity?,
        travelDateIso: String,
        capacityText: String,
        acceptedCargoTypes: Set<CargoType>,
        availableSpace: String,
        priceText: String,
        isNegotiable: Boolean,
        contactName: String,
        phoneNumber: String,
        truckType: com.example.data.model.TruckType = com.example.data.model.TruckType.MEDIUM_TRUCK,
        customTruckType: String = ""
    ): Map<String, ValidationError> {
        val errors = mutableMapOf<String, ValidationError>()
        if (departureCity == null) {
            errors["departure"] = ValidationError.REQUIRED_DEPARTURE_CITY
        }
        if (destinationCity == null) {
            errors["destination"] = ValidationError.REQUIRED_DESTINATION_CITY
        }
        if (departureCity != null && destinationCity != null &&
            (departureCity.id == destinationCity.id ||
                departureCity.nameFr.equals(destinationCity.nameFr, ignoreCase = true))
        ) {
            errors["destination"] = ValidationError.SAME_DEPARTURE_AND_DESTINATION
        }
        if (travelDateIso.isBlank()) {
            errors["date"] = ValidationError.REQUIRED_DATE
        }
        if (truckType == com.example.data.model.TruckType.OTHER &&
            InputSanitizer.sanitizeSingleLine(customTruckType, MAX_CUSTOM_TYPE_LEN).isBlank()
        ) {
            errors["customTruckType"] = ValidationError.REQUIRED_CUSTOM_TRUCK_TYPE
        }
        val capacity = capacityText.replace(",", ".").toDoubleOrNull()
        if (capacity == null || capacity <= 0.0 || capacity > 80.0) {
            errors["capacity"] = ValidationError.INVALID_CAPACITY_TONS
        }
        if (acceptedCargoTypes.isEmpty()) {
            errors["acceptedCargo"] = ValidationError.REQUIRED_ACCEPTED_CARGO_TYPES
        }
        if (priceText.isNotBlank()) {
            val price = priceText.toIntOrNull()
            if (price == null || price <= 0 || price > MAX_PRICE_MAD) {
                errors["price"] = ValidationError.INVALID_PRICE
            }
        } else if (!isNegotiable) {
            errors["price"] = ValidationError.INVALID_PRICE
        }
        if (InputSanitizer.sanitizeSingleLine(contactName, MAX_NAME_LEN).isBlank()) {
            errors["name"] = ValidationError.REQUIRED_NAME
        }
        if (!isValidMoroccanOrIntlPhone(phoneNumber)) {
            errors["phone"] = ValidationError.INVALID_PHONE
        }
        return errors
    }

    fun validateCargoRequest(
        pickupCity: MoroccanCity?,
        destinationCity: MoroccanCity?,
        cargoDescription: String,
        weightText: String,
        weightUnit: WeightUnit,
        pickupDateIso: String,
        deliveryDateIso: String,
        budgetText: String,
        isNegotiable: Boolean,
        contactName: String,
        phoneNumber: String,
        cargoType: CargoType = CargoType.PALLETS,
        customCargoType: String = ""
    ): Map<String, ValidationError> {
        val errors = mutableMapOf<String, ValidationError>()
        if (pickupCity == null) {
            errors["departure"] = ValidationError.REQUIRED_DEPARTURE_CITY
        }
        if (destinationCity == null) {
            errors["destination"] = ValidationError.REQUIRED_DESTINATION_CITY
        }
        if (pickupCity != null && destinationCity != null &&
            (pickupCity.id == destinationCity.id ||
                pickupCity.nameFr.equals(destinationCity.nameFr, ignoreCase = true))
        ) {
            errors["destination"] = ValidationError.SAME_DEPARTURE_AND_DESTINATION
        }
        if (cargoType == CargoType.OTHER &&
            InputSanitizer.sanitizeSingleLine(customCargoType, MAX_CUSTOM_TYPE_LEN).isBlank()
        ) {
            errors["customCargoType"] = ValidationError.REQUIRED_CUSTOM_CARGO_TYPE
        }
        val cleanDesc = InputSanitizer.sanitizeMultiline(cargoDescription, MAX_DESCRIPTION_LEN)
        if (cleanDesc.isBlank()) {
            errors["description"] = ValidationError.REQUIRED_CARGO_DESCRIPTION
        }
        val weight = weightText.replace(",", ".").toDoubleOrNull()
        val maxLimit = if (weightUnit == WeightUnit.TONS) 80.0 else 80_000.0
        if (weight == null || weight <= 0.0 || weight > maxLimit) {
            errors["weight"] = ValidationError.INVALID_WEIGHT
        }
        if (pickupDateIso.isBlank()) {
            errors["pickupDate"] = ValidationError.REQUIRED_DATE
        }
        if (deliveryDateIso.isBlank()) {
            errors["deliveryDate"] = ValidationError.REQUIRED_DATE
        } else if (pickupDateIso.isNotBlank() && deliveryDateIso < pickupDateIso) {
            errors["deliveryDate"] = ValidationError.DELIVERY_BEFORE_PICKUP
        }
        if (budgetText.isNotBlank()) {
            val budget = budgetText.toIntOrNull()
            if (budget == null || budget <= 0 || budget > MAX_PRICE_MAD) {
                errors["price"] = ValidationError.INVALID_PRICE
            }
        } else if (!isNegotiable) {
            errors["price"] = ValidationError.INVALID_PRICE
        }
        if (InputSanitizer.sanitizeSingleLine(contactName, MAX_NAME_LEN).isBlank()) {
            errors["name"] = ValidationError.REQUIRED_NAME
        }
        if (!isValidMoroccanOrIntlPhone(phoneNumber)) {
            errors["phone"] = ValidationError.INVALID_PHONE
        }
        return errors
    }

    fun validateProfileUpdate(
        fullName: String,
        phoneNumber: String,
        email: String
    ): Map<String, ValidationError> {
        val errors = mutableMapOf<String, ValidationError>()
        if (InputSanitizer.sanitizeSingleLine(fullName, MAX_NAME_LEN).isBlank()) {
            errors["name"] = ValidationError.REQUIRED_NAME
        }
        if (phoneNumber.isNotBlank() && !isValidMoroccanOrIntlPhone(phoneNumber)) {
            errors["profilePhone"] = ValidationError.INVALID_PHONE
        }
        if (email.isNotBlank() && !isValidEmail(email)) {
            errors["email"] = ValidationError.INVALID_EMAIL
        }
        return errors
    }
}
