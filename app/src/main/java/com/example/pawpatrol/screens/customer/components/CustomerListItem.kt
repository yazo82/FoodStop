package com.example.pawpatrol.screens.customer.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview  // Add this import
import androidx.compose.ui.unit.dp
import com.example.pawpatrol.models.Customer
import com.example.pawpatrol.ui.theme.PawPatrolTheme
import androidx.compose.ui.tooling.preview.PreviewParameter

@Composable
fun CustomerListItem(
    customer: Customer,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = customer.name,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = customer.phone,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = customer.address,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Preview
@Composable
fun CustomerListItemPreview() {
    PawPatrolTheme {
        CustomerListItem(
            customer = Customer(
                phone = "123-456-7890",
                name = "John Doe",
                address = "123 Main Street",
                email = "john.doe@example.com"
            )
        )
    }
}