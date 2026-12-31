package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.SportsTennis
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.ActivityType

fun ActivityType.icon(): ImageVector =
  when (this) {
    ActivityType.WALKING -> Icons.AutoMirrored.Rounded.DirectionsWalk
    ActivityType.CYCLING -> Icons.AutoMirrored.Rounded.DirectionsBike
    ActivityType.BADMINTON -> Icons.Rounded.SportsTennis
    ActivityType.GYM -> Icons.Rounded.FitnessCenter
    ActivityType.OTHER -> Icons.Rounded.Bolt
  }
