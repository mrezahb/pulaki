package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RequestQuote
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.AccountIconKey
import com.example.data.model.CategoryIconKey

fun AccountIconKey.toImageVector(): ImageVector =
  when (this) {
    AccountIconKey.CREDIT_CARD -> Icons.Rounded.CreditCard
    AccountIconKey.WALLET -> Icons.Rounded.AccountBalanceWallet
    AccountIconKey.CASH -> Icons.Rounded.Payments
    AccountIconKey.BANK -> Icons.Rounded.AccountBalance
    AccountIconKey.SAVINGS -> Icons.Rounded.Savings
    AccountIconKey.LOAN -> Icons.Rounded.RequestQuote
    AccountIconKey.HANDSHAKE -> Icons.Rounded.Handshake
  }

fun CategoryIconKey.toImageVector(): ImageVector =
  when (this) {
    CategoryIconKey.RESTAURANT -> Icons.Rounded.Restaurant
    CategoryIconKey.CAR -> Icons.Rounded.DirectionsCar
    CategoryIconKey.SHOPPING -> Icons.Rounded.ShoppingBag
    CategoryIconKey.RECEIPT -> Icons.Rounded.ReceiptLong
    CategoryIconKey.HOME -> Icons.Rounded.Home
    CategoryIconKey.HEART -> Icons.Rounded.Favorite
    CategoryIconKey.COFFEE -> Icons.Rounded.LocalCafe
    CategoryIconKey.PHONE -> Icons.Rounded.PhoneAndroid
    CategoryIconKey.GIFT -> Icons.Rounded.CardGiftcard
    CategoryIconKey.SALARY -> Icons.Rounded.Payments
    CategoryIconKey.FREELANCE -> Icons.Rounded.Work
    CategoryIconKey.PROFIT -> Icons.Rounded.TrendingUp
    CategoryIconKey.REFUND -> Icons.Rounded.AttachMoney
    CategoryIconKey.LOAN -> Icons.Rounded.RequestQuote
    CategoryIconKey.ENTERTAINMENT -> Icons.Rounded.LocalCafe
    CategoryIconKey.OTHER -> Icons.Rounded.Category
  }
