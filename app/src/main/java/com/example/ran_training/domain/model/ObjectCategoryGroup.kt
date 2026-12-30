package com.example.ran_training.domain.model

/**
 * Thematic category filter for the 1,388-item Objects catalog.
 */
enum class ObjectCategoryGroup(val catalogGroups: Set<String>) {
    ALL(emptySet()),
    ANIMALS_NATURE(setOf("animals-nature")),
    FOOD_DRINK(setOf("food-drink")),
    TRAVEL_PLACES(setOf("travel-places")),
    OBJECTS(setOf("objects")),
    ACTIVITIES(setOf("activities")),
    PEOPLE_SMILEYS(setOf("people-body")),
    SYMBOLS(setOf("symbols"));

    fun matches(groupKey: String): Boolean =
        this == ALL || groupKey in catalogGroups
}
