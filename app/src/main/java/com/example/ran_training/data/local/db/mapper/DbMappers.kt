package com.example.ran_training.data.local.db.mapper

import com.example.ran_training.data.local.db.entity.CustomStimulusSetEntity
import com.example.ran_training.data.local.db.entity.ProfileEntity
import com.example.ran_training.data.local.db.entity.SessionEntity
import com.example.ran_training.domain.model.CustomStimulusSet
import com.example.ran_training.domain.model.SessionRecord
import com.example.ran_training.domain.model.UserProfile

private const val UNIT_SEPARATOR = "\u001F"

fun ProfileEntity.toDomain(): UserProfile = UserProfile(
    id = id,
    name = name,
    avatarColorHex = avatarColorHex,
    ageGroup = ageGroup,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    isDefault = isDefault
)

fun UserProfile.toEntity(): ProfileEntity = ProfileEntity(
    id = id,
    name = name,
    avatarColorHex = avatarColorHex,
    ageGroup = ageGroup,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    isDefault = isDefault
)

fun SessionEntity.toDomain(): SessionRecord = SessionRecord(
    id = id,
    profileId = profileId,
    timestampEpochMs = timestampEpochMs,
    category = category,
    trainingMode = trainingMode,
    language = language,
    rows = rows,
    columns = columns,
    totalItems = totalItems,
    completedItems = completedItems,
    durationMs = durationMs,
    errorCount = errorCount,
    selfCorrectionCount = selfCorrectionCount,
    itemsPerSecond = itemsPerSecond,
    avgTimePerItemMs = avgTimePerItemMs,
    accuracyPercent = accuracyPercent,
    matrixSeed = matrixSeed,
    timerMode = timerMode,
    stroopInstruction = stroopInstruction,
    notes = notes,
    audioFilePath = audioFilePath
)

fun SessionRecord.toEntity(): SessionEntity = SessionEntity(
    id = id,
    profileId = profileId,
    timestampEpochMs = timestampEpochMs,
    category = category,
    trainingMode = trainingMode,
    language = language,
    rows = rows,
    columns = columns,
    totalItems = totalItems,
    completedItems = completedItems,
    durationMs = durationMs,
    errorCount = errorCount,
    selfCorrectionCount = selfCorrectionCount,
    itemsPerSecond = itemsPerSecond,
    avgTimePerItemMs = avgTimePerItemMs,
    accuracyPercent = accuracyPercent,
    matrixSeed = matrixSeed,
    timerMode = timerMode,
    stroopInstruction = stroopInstruction,
    notes = notes,
    audioFilePath = audioFilePath
)

fun CustomStimulusSetEntity.toDomain(): CustomStimulusSet = CustomStimulusSet(
    id = id,
    profileId = profileId,
    name = name,
    category = category,
    language = language,
    items = if (itemsSerialized.isEmpty()) {
        emptyList()
    } else {
        itemsSerialized.split(UNIT_SEPARATOR).filter { it.isNotEmpty() }
    },
    createdAtEpochMs = createdAtEpochMs
)

fun CustomStimulusSet.toEntity(): CustomStimulusSetEntity = CustomStimulusSetEntity(
    id = id,
    profileId = profileId,
    name = name,
    category = category,
    language = language,
    itemsSerialized = items.joinToString(separator = UNIT_SEPARATOR),
    createdAtEpochMs = createdAtEpochMs
)
