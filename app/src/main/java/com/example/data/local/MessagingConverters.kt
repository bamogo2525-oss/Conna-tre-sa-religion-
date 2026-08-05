package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.messaging.MessageStatus
import com.example.data.messaging.MessageType
import com.example.data.messaging.StatusType

class MessagingConverters {
    @TypeConverter
    fun fromMessageType(value: MessageType): String = value.name

    @TypeConverter
    fun toMessageType(value: String): MessageType = MessageType.valueOf(value)

    @TypeConverter
    fun fromMessageStatus(value: MessageStatus): String = value.name

    @TypeConverter
    fun toMessageStatus(value: String): MessageStatus = MessageStatus.valueOf(value)

    @TypeConverter
    fun fromStatusType(value: StatusType): String = value.name

    @TypeConverter
    fun toStatusType(value: String): StatusType = StatusType.valueOf(value)

    @TypeConverter
    fun fromList(value: List<String>): String = value.joinToString(",")

    @TypeConverter
    fun toList(value: String): List<String> = if (value.isEmpty()) emptyList() else value.split(",")
}
