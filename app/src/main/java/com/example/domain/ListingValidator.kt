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
    WEAK_PASSWORD
}

object ListingValidator {

    fun isValidMoroccanOrIntlPhone(raw: String): Boolean {
        val digits = raw.filter { it.isDigit() || it == '+' }
        val numericOnly = digits.removePrefix("+")
        return numericOnly.length in 9..15 && numericOnly.all { it.isDigit() }
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 5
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
        phoneNumber: String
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
        val capacity = capacityText.replace(",", ".").toDoubleOrNull()
        if (capacity == null || capacity <= 0.0 || capacity > 80.0) {
            errors["capacity"] = ValidationError.INVALID_CAPACITY_TONS
        }
        if (acceptedCargoTypes.isEmpty()) {
            errors["acceptedCargo"] = ValidationError.REQUIRED_ACCEPTED_CARGO_TYPES
        }
        if (availableSpace.isBlank()) {
            errors["space"] = ValidationError.REQUIRED_AVAILABLE_SPACE
        }
        if (priceText.isNotBlank()) {
            val price = priceText.toIntOrNull()
            if (price == null || price <= 0) {
                errors["price"] = ValidationError.INVALID_PRICE
            }
        } else if (!isNegotiable) {
            errors["price"] = ValidationError.INVALID_PRICE
        }
        if (contactName.isBlank()) {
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
        phoneNumber: String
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
        if (cargoDescription.isBlank()) {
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
            if (budget == null || budget <= 0) {
                errors["price"] = ValidationError.INVALID_PRICE
            }
        } else if (!isNegotiable) {
            errors["price"] = ValidationError.INVALID_PRICE
        }
        if (contactName.isBlank()) {
            errors["name"] = ValidationError.REQUIRED_NAME
        }
        if (!isValidMoroccanOrIntlPhone(phoneNumber)) {
            errors["phone"] = ValidationError.INVALID_PHONE
        }
        return errors
    }

    fun validateRegistration(
        fullName: String,
        phoneNumber: String,
        email: String,
        password: String
    ): Map<String, ValidationError> {
        val errors = mutableMapOf<String, ValidationError>()
        if (fullName.isBlank()) errors["name"] = ValidationError.REQUIRED_NAME
        if (!isValidMoroccanOrIntlPhone(phoneNumber)) errors["phone"] = ValidationError.INVALID_PHONE
        if (email.isNotBlank() && !isValidEmail(email)) errors["email"] = ValidationError.INVALID_EMAIL
        if (password.length < 6) errors["password"] = ValidationError.WEAK_PASSWORD
        return errors
    }
}
