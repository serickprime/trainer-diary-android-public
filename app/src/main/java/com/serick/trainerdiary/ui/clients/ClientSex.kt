package com.serick.trainerdiary.ui.clients

const val CLIENT_SEX_MALE = "\u041c\u0443\u0436\u0441\u043a\u043e\u0439"
const val CLIENT_SEX_FEMALE = "\u0416\u0435\u043d\u0441\u043a\u0438\u0439"

fun canonicalClientSex(value: String): String? = when (value.trim()) {
    "\u041c", "\u041c\u0443\u0436\u0441\u043a\u043e\u0439" -> CLIENT_SEX_MALE
    "\u0416", "\u0416\u0435\u043d\u0441\u043a\u0438\u0439" -> CLIENT_SEX_FEMALE
    else -> null
}
