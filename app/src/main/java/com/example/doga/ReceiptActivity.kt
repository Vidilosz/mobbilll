package com.example.doga

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class ReceiptActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PLATE = "extra_plate"
        const val EXTRA_ARRIVAL_TIME = "extra_arrival_time"
        const val EXTRA_DEPARTURE_TIME = "extra_departure_time"
        const val EXTRA_FEE = "extra_fee"
        const val EXTRA_DURATION_MILLIS = "extra_duration_millis"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val plate = intent.getStringExtra(EXTRA_PLATE) ?: "N/A"
        val arrivalTime = intent.getLongExtra(EXTRA_ARRIVAL_TIME, 0L)
        val departureTime = intent.getLongExtra(EXTRA_DEPARTURE_TIME, 0L)
        val fee = intent.getIntExtra(EXTRA_FEE, 0)
        val durationMillis = intent.getLongExtra(EXTRA_DURATION_MILLIS, 0L)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ReceiptScreen(
                        plate = plate,
                        arrivalTime = arrivalTime,
                        departureTime = departureTime,
                        fee = fee,
                        durationMillis = durationMillis,
                        onBackClicked = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptScreen(
    plate: String,
    arrivalTime: Long,
    departureTime: Long,
    fee: Int,
    durationMillis: Long,
    onBackClicked: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "FIZETÉSI BIZONYLAT",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                ReceiptRow(label = "Autó rendszáma:", value = plate, isHighlight = true)
                Spacer(modifier = Modifier.height(12.dp))
                ReceiptRow(
                    label = "Érkezés időpontja:",
                    value = TimeUtils.formatDateTime(arrivalTime)
                )
                Spacer(modifier = Modifier.height(12.dp))
                ReceiptRow(
                    label = "Távozás időpontja:",
                    value = TimeUtils.formatDateTime(departureTime)
                )
                Spacer(modifier = Modifier.height(12.dp))
                ReceiptRow(
                    label = "Parkolási idő:",
                    value = TimeUtils.formatDuration(durationMillis)
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                ReceiptRow(
                    label = "Fizetendő összeg:",
                    value = "$fee Ft",
                    isHighlight = true
                )

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onBackClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Vissza a parkolóhoz",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String, isHighlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (isHighlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (isHighlight) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
