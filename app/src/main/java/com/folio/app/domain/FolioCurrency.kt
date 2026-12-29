package com.folio.app.domain

import androidx.compose.runtime.Immutable

@Immutable
enum class CurrencyScaleTier(
    val defaultMonthlyBudgetCents: Long,
    val defaultCategoryLimitCents: Long,
    val sliderBudgetMin: Float,
    val sliderBudgetMax: Float,
    val sliderBudgetStep: Long,
    val sliderCategoryMin: Float,
    val sliderCategoryMax: Float,
    val sliderCategoryStep: Long,
    val quickBudgetDeltas: List<Pair<String, Long>>,
    val quickCategoryDeltas: List<Pair<String, Long>>
) {
    LKR_CUSTOM(
        defaultMonthlyBudgetCents = 18_500_000L,
        defaultCategoryLimitCents = 2_500_000L,
        sliderBudgetMin = 25_000f,
        sliderBudgetMax = 500_000f,
        sliderBudgetStep = 5_000L,
        sliderCategoryMin = 5_000f,
        sliderCategoryMax = 150_000f,
        sliderCategoryStep = 1_000L,
        quickBudgetDeltas = listOf(
            "-10k" to -1_000_000L,
            "-5k" to -500_000L,
            "+5k" to 500_000L,
            "+10k" to 1_000_000L,
            "+25k" to 2_500_000L
        ),
        quickCategoryDeltas = listOf(
            "-5k" to -500_000L,
            "+5k" to 500_000L,
            "+10k" to 1_000_000L
        )
    ),
    MAJOR_UNIT(
        defaultMonthlyBudgetCents = 250_000L,
        defaultCategoryLimitCents = 40_000L,
        sliderBudgetMin = 500f,
        sliderBudgetMax = 10_000f,
        sliderBudgetStep = 50L,
        sliderCategoryMin = 50f,
        sliderCategoryMax = 3_000f,
        sliderCategoryStep = 25L,
        quickBudgetDeltas = listOf(
            "-250" to -25_000L,
            "-100" to -10_000L,
            "+100" to 10_000L,
            "+250" to 25_000L,
            "+500" to 50_000L
        ),
        quickCategoryDeltas = listOf(
            "-50" to -5_000L,
            "+50" to 5_000L,
            "+100" to 10_000L
        )
    ),
    MID_UNIT(
        defaultMonthlyBudgetCents = 1_000_000L,
        defaultCategoryLimitCents = 180_000L,
        sliderBudgetMin = 1_000f,
        sliderBudgetMax = 40_000f,
        sliderBudgetStep = 250L,
        sliderCategoryMin = 100f,
        sliderCategoryMax = 10_000f,
        sliderCategoryStep = 50L,
        quickBudgetDeltas = listOf(
            "-500" to -50_000L,
            "-250" to -25_000L,
            "+250" to 25_000L,
            "+500" to 50_000L,
            "+1k" to 100_000L
        ),
        quickCategoryDeltas = listOf(
            "-100" to -10_000L,
            "+100" to 10_000L,
            "+250" to 25_000L
        )
    ),
    HUNDRED_UNIT(
        defaultMonthlyBudgetCents = 6_000_000L,
        defaultCategoryLimitCents = 1_000_000L,
        sliderBudgetMin = 10_000f,
        sliderBudgetMax = 250_000f,
        sliderBudgetStep = 1_000L,
        sliderCategoryMin = 1_000f,
        sliderCategoryMax = 60_000f,
        sliderCategoryStep = 500L,
        quickBudgetDeltas = listOf(
            "-5k" to -500_000L,
            "-2k" to -200_000L,
            "+2k" to 200_000L,
            "+5k" to 500_000L,
            "+10k" to 1_000_000L
        ),
        quickCategoryDeltas = listOf(
            "-1k" to -100_000L,
            "+1k" to 100_000L,
            "+5k" to 500_000L
        )
    ),
    THOUSAND_UNIT(
        defaultMonthlyBudgetCents = 50_000_000L,
        defaultCategoryLimitCents = 8_000_000L,
        sliderBudgetMin = 50_000f,
        sliderBudgetMax = 2_000_000f,
        sliderBudgetStep = 10_000L,
        sliderCategoryMin = 5_000f,
        sliderCategoryMax = 500_000f,
        sliderCategoryStep = 2_500L,
        quickBudgetDeltas = listOf(
            "-25k" to -2_500_000L,
            "-10k" to -1_000_000L,
            "+10k" to 1_000_000L,
            "+25k" to 2_500_000L,
            "+50k" to 5_000_000L
        ),
        quickCategoryDeltas = listOf(
            "-5k" to -500_000L,
            "+5k" to 500_000L,
            "+15k" to 1_500_000L
        )
    )
}

@Immutable
data class FolioCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val regionKeywords: String,
    val spaceAfterSymbol: Boolean,
    val demoScale: Double,
    val tier: CurrencyScaleTier
) {
    val defaultMonthlyBudgetCents: Long get() = tier.defaultMonthlyBudgetCents
    val defaultCategoryLimitCents: Long get() = tier.defaultCategoryLimitCents
    val sliderBudgetMin: Float get() = tier.sliderBudgetMin
    val sliderBudgetMax: Float get() = tier.sliderBudgetMax
    val sliderBudgetStep: Long get() = tier.sliderBudgetStep
    val sliderCategoryMin: Float get() = tier.sliderCategoryMin
    val sliderCategoryMax: Float get() = tier.sliderCategoryMax
    val sliderCategoryStep: Long get() = tier.sliderCategoryStep
    val quickBudgetDeltas: List<Pair<String, Long>> get() = tier.quickBudgetDeltas
    val quickCategoryDeltas: List<Pair<String, Long>> get() = tier.quickCategoryDeltas

    fun prefixString(): String = if (spaceAfterSymbol) "$symbol " else symbol

    companion object {
        val LKR = FolioCurrency("LKR", "Rs", "Sri Lankan Rupee", "Sri Lanka Colombo", true, 1.0, CurrencyScaleTier.LKR_CUSTOM)
        val USD = FolioCurrency("USD", "$", "US Dollar", "United States America USA", false, 0.01, CurrencyScaleTier.MAJOR_UNIT)
        val EUR = FolioCurrency("EUR", "€", "Euro", "Europe EU Eurozone Germany France Spain Italy", false, 0.01, CurrencyScaleTier.MAJOR_UNIT)
        val GBP = FolioCurrency("GBP", "£", "British Pound", "United Kingdom Britain England UK", false, 0.008, CurrencyScaleTier.MAJOR_UNIT)
        val INR = FolioCurrency("INR", "₹", "Indian Rupee", "India Mumbai Delhi", false, 0.3, CurrencyScaleTier.HUNDRED_UNIT)
        val AUD = FolioCurrency("AUD", "A$", "Australian Dollar", "Australia Sydney Melbourne", false, 0.015, CurrencyScaleTier.MAJOR_UNIT)
        val CAD = FolioCurrency("CAD", "C$", "Canadian Dollar", "Canada Toronto Vancouver", false, 0.014, CurrencyScaleTier.MAJOR_UNIT)
        val SGD = FolioCurrency("SGD", "S$", "Singapore Dollar", "Singapore", false, 0.013, CurrencyScaleTier.MAJOR_UNIT)
        val AED = FolioCurrency("AED", "AED", "UAE Dirham", "United Arab Emirates Dubai Abu Dhabi", true, 0.036, CurrencyScaleTier.MID_UNIT)
        val JPY = FolioCurrency("JPY", "¥", "Japanese Yen", "Japan Tokyo", false, 0.5, CurrencyScaleTier.THOUSAND_UNIT)
        val CHF = FolioCurrency("CHF", "CHF", "Swiss Franc", "Switzerland Zurich Geneva", true, 0.009, CurrencyScaleTier.MAJOR_UNIT)
        val CNY = FolioCurrency("CNY", "¥", "Chinese Yuan", "China Renminbi Beijing Shanghai", false, 0.07, CurrencyScaleTier.MID_UNIT)

        val popular: List<FolioCurrency> = listOf(
            LKR, USD, EUR, GBP, INR, AUD, CAD, SGD, AED, JPY, CHF, CNY
        )

        val entries: List<FolioCurrency> = listOf(
            LKR, USD, EUR, GBP, INR, AUD, CAD, SGD, AED, JPY, CHF, CNY,
            FolioCurrency("AFN", "؋", "Afghan Afghani", "Afghanistan Kabul", false, 0.24, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("ALL", "L", "Albanian Lek", "Albania Tirana", false, 0.32, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("DZD", "د.ج", "Algerian Dinar", "Algeria Algiers", true, 0.45, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("AOA", "Kz", "Angolan Kwanza", "Angola Luanda", true, 3.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("ARS", "$", "Argentine Peso", "Argentina Buenos Aires", false, 3.3, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("AMD", "֏", "Armenian Dram", "Armenia Yerevan", false, 1.3, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("AWG", "ƒ", "Aruban Florin", "Aruba", false, 0.018, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("AZN", "₼", "Azerbaijani Manat", "Azerbaijan Baku", false, 0.017, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BSD", "B$", "Bahamian Dollar", "Bahamas Nassau", false, 0.01, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BHD", "BD", "Bahraini Dinar", "Bahrain Manama", true, 0.004, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BDT", "৳", "Bangladeshi Taka", "Bangladesh Dhaka", false, 0.4, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("BBD", "Bds$", "Barbadian Dollar", "Barbados Bridgetown", false, 0.02, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BYN", "Br", "Belarusian Ruble", "Belarus Minsk", true, 0.032, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("BZD", "BZ$", "Belize Dollar", "Belize", false, 0.02, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BMD", "$", "Bermudian Dollar", "Bermuda", false, 0.01, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BTN", "Nu.", "Bhutanese Ngultrum", "Bhutan Thimphu", true, 0.3, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("BOB", "Bs", "Bolivian Boliviano", "Bolivia La Paz", true, 0.07, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("BAM", "KM", "Bosnia-Herzegovina Mark", "Bosnia Herzegovina Sarajevo", true, 0.018, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BWP", "P", "Botswana Pula", "Botswana Gaborone", false, 0.13, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("BRL", "R$", "Brazilian Real", "Brazil Sao Paulo Rio", false, 0.055, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("BND", "B$", "Brunei Dollar", "Brunei", false, 0.013, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BGN", "лв", "Bulgarian Lev", "Bulgaria Sofia", true, 0.018, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("BIF", "FBu", "Burundian Franc", "Burundi", true, 9.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("KHR", "៛", "Cambodian Riel", "Cambodia Phnom Penh", false, 13.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("CVE", "Esc", "Cape Verdean Escudo", "Cabo Verde Cape Verde", true, 1.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("KYD", "CI$", "Cayman Islands Dollar", "Cayman Islands", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("XAF", "FCFA", "Central African CFA Franc", "Cameroon Gabon Congo Chad", true, 6.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("XPF", "₣", "CFP Franc", "French Polynesia New Caledonia", true, 1.1, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("CLP", "$", "Chilean Peso", "Chile Santiago", false, 3.2, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("COP", "$", "Colombian Peso", "Colombia Bogota Medellin", false, 14.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("KMF", "CF", "Comorian Franc", "Comoros", true, 4.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("CDF", "FC", "Congolese Franc", "DR Congo Kinshasa", true, 9.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("CRC", "₡", "Costa Rican Colón", "Costa Rica San Jose", false, 1.7, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("CUP", "$", "Cuban Peso", "Cuba Havana", false, 0.24, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("CZK", "Kč", "Czech Koruna", "Czechia Czech Republic Prague", true, 0.23, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("DKK", "kr", "Danish Krone", "Denmark Copenhagen", true, 0.07, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("DJF", "Fdj", "Djiboutian Franc", "Djibouti", true, 1.8, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("DOP", "RD$", "Dominican Peso", "Dominican Republic Santo Domingo", false, 0.6, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("XCD", "EC$", "East Caribbean Dollar", "Caribbean Antigua Grenada Saint Lucia", false, 0.027, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("EGP", "E£", "Egyptian Pound", "Egypt Cairo", false, 0.49, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("ERN", "Nfk", "Eritrean Nakfa", "Eritrea", true, 0.15, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("SZL", "E", "Eswatini Lilangeni", "Eswatini Swaziland", false, 0.18, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("ETB", "Br", "Ethiopian Birr", "Ethiopia Addis Ababa", true, 0.4, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("FJD", "FJ$", "Fijian Dollar", "Fiji Suva", false, 0.022, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("GMD", "D", "Gambian Dalasi", "Gambia", false, 0.7, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("GEL", "₾", "Georgian Lari", "Georgia Tbilisi", false, 0.027, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("GHS", "₵", "Ghanaian Cedi", "Ghana Accra", false, 0.15, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("GIP", "£", "Gibraltar Pound", "Gibraltar", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("GTQ", "Q", "Guatemalan Quetzal", "Guatemala", false, 0.078, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("GNF", "FG", "Guinean Franc", "Guinea Conakry", true, 28.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("GYD", "G$", "Guyanese Dollar", "Guyana", false, 2.1, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("HTG", "G", "Haitian Gourde", "Haiti", false, 1.3, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("HNL", "L", "Honduran Lempira", "Honduras", false, 0.25, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("HKD", "HK$", "Hong Kong Dollar", "Hong Kong", false, 0.078, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("HUF", "Ft", "Hungarian Forint", "Hungary Budapest", true, 3.6, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("ISK", "kr", "Icelandic Króna", "Iceland Reykjavik", true, 1.38, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("IDR", "Rp", "Indonesian Rupiah", "Indonesia Jakarta Bali", false, 52.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("IRR", "﷼", "Iranian Rial", "Iran Tehran", true, 140.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("IQD", "ع.د", "Iraqi Dinar", "Iraq Baghdad", true, 4.4, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("ILS", "₪", "Israeli New Shekel", "Israel Tel Aviv Jerusalem", false, 0.037, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("JMD", "J$", "Jamaican Dollar", "Jamaica Kingston", false, 1.55, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("JOD", "JD", "Jordanian Dinar", "Jordan Amman", true, 0.007, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("KZT", "₸", "Kazakhstani Tenge", "Kazakhstan Astana Almaty", false, 1.6, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("KES", "KSh", "Kenyan Shilling", "Kenya Nairobi", true, 0.43, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("KWD", "KD", "Kuwaiti Dinar", "Kuwait", true, 0.003, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("KGS", "с", "Kyrgystani Som", "Kyrgyzstan Bishkek", true, 0.29, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("LAK", "₭", "Lao Kip", "Laos Vientiane", false, 72.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("LBP", "L£", "Lebanese Pound", "Lebanon Beirut", false, 300.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("LSL", "L", "Lesotho Loti", "Lesotho", false, 0.18, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("LRD", "L$", "Liberian Dollar", "Liberia", false, 1.9, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("LYD", "LD", "Libyan Dinar", "Libya Tripoli", true, 0.048, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MOP", "MOP$", "Macanese Pataca", "Macau Macao", false, 0.08, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MGA", "Ar", "Malagasy Ariary", "Madagascar", true, 15.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("MWK", "MK", "Malawian Kwacha", "Malawi", true, 5.8, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("MYR", "RM", "Malaysian Ringgit", "Malaysia Kuala Lumpur", false, 0.044, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MVR", "Rf", "Maldivian Rufiyaa", "Maldives Male", true, 0.15, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MRU", "UM", "Mauritanian Ouguiya", "Mauritania", true, 0.39, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("MUR", "₨", "Mauritian Rupee", "Mauritius", false, 0.46, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("MXN", "Mex$", "Mexican Peso", "Mexico", false, 0.19, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MDL", "L", "Moldovan Leu", "Moldova Chisinau", true, 0.18, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MNT", "₮", "Mongolian Tögrög", "Mongolia Ulaanbaatar", false, 11.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("MAD", "MAD", "Moroccan Dirham", "Morocco Casablanca Marrakech", true, 0.1, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("MZN", "MT", "Mozambican Metical", "Mozambique Maputo", true, 0.64, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("MMK", "K", "Myanmar Kyat", "Myanmar Burma Yangon", false, 7.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("NAD", "N$", "Namibian Dollar", "Namibia Windhoek", false, 0.18, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("NPR", "रू", "Nepalese Rupee", "Nepal Kathmandu", true, 0.45, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("NZD", "NZ$", "New Zealand Dollar", "New Zealand Auckland Wellington", false, 0.017, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("NIO", "C$", "Nicaraguan Córdoba", "Nicaragua Managua", false, 0.37, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("NGN", "₦", "Nigerian Naira", "Nigeria Lagos Abuja", false, 5.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("MKD", "ден", "North Macedonian Denar", "North Macedonia Skopje", true, 0.56, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("NOK", "kr", "Norwegian Krone", "Norway Oslo", true, 0.11, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("OMR", "OMR", "Omani Rial", "Oman Muscat", true, 0.004, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("PKR", "Rs", "Pakistani Rupee", "Pakistan Karachi Lahore Islamabad", true, 0.93, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("PAB", "B/.", "Panamanian Balboa", "Panama", true, 0.01, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("PGK", "K", "Papua New Guinean Kina", "Papua New Guinea", false, 0.04, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("PYG", "₲", "Paraguayan Guaraní", "Paraguay Asuncion", false, 26.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("PEN", "S/", "Peruvian Sol", "Peru Lima", false, 0.037, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("PHP", "₱", "Philippine Peso", "Philippines Manila Cebu", false, 0.58, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("PLN", "zł", "Polish Złoty", "Poland Warsaw Krakow", true, 0.04, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("QAR", "QR", "Qatari Riyal", "Qatar Doha", true, 0.036, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("RON", "lei", "Romanian Leu", "Romania Bucharest", true, 0.046, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("RUB", "₽", "Russian Ruble", "Russia Moscow", false, 0.95, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("RWF", "FRw", "Rwandan Franc", "Rwanda Kigali", true, 4.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("WST", "WS$", "Samoan Tālā", "Samoa", false, 0.027, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("SAR", "SAR", "Saudi Riyal", "Saudi Arabia Riyadh Jeddah", true, 0.037, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("RSD", "din", "Serbian Dinar", "Serbia Belgrade", true, 1.08, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("SCR", "SR", "Seychellois Rupee", "Seychelles", true, 0.14, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("SLE", "Le", "Sierra Leonean Leone", "Sierra Leone", true, 0.22, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("SBD", "SI$", "Solomon Islands Dollar", "Solomon Islands", false, 0.084, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("SOS", "Sh", "Somali Shilling", "Somalia Mogadishu", true, 1.9, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("ZAR", "R", "South African Rand", "South Africa Johannesburg Cape Town", false, 0.18, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("KRW", "₩", "South Korean Won", "South Korea Seoul", false, 4.6, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("SSP", "£", "South Sudanese Pound", "South Sudan", false, 4.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("SDG", "SDG", "Sudanese Pound", "Sudan Khartoum", true, 2.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("SRD", "$", "Surinamese Dollar", "Suriname", false, 0.35, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("SEK", "kr", "Swedish Krona", "Sweden Stockholm", true, 0.11, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("SYP", "£S", "Syrian Pound", "Syria Damascus", false, 43.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("TWD", "NT$", "New Taiwan Dollar", "Taiwan Taipei", false, 0.32, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("TJS", "SM", "Tajikistani Somoni", "Tajikistan", true, 0.11, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("TZS", "TSh", "Tanzanian Shilling", "Tanzania Dar es Salaam", true, 9.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("THB", "฿", "Thai Baht", "Thailand Bangkok", false, 0.34, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("TOP", "T$", "Tongan Paʻanga", "Tonga", false, 0.023, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("TTD", "TT$", "Trinidad & Tobago Dollar", "Trinidad Tobago", false, 0.068, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("TND", "DT", "Tunisian Dinar", "Tunisia Tunis", true, 0.031, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("TRY", "₺", "Turkish Lira", "Turkey Istanbul Ankara", false, 0.34, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("TMT", "m", "Turkmenistan Manat", "Turkmenistan", true, 0.035, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("UGX", "USh", "Ugandan Shilling", "Uganda Kampala", true, 12.5, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("UAH", "₴", "Ukrainian Hryvnia", "Ukraine Kyiv", false, 0.41, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("UYU", "\$U", "Uruguayan Peso", "Uruguay Montevideo", false, 0.42, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("UZS", "soʻm", "Uzbekistani Soʻm", "Uzbekistan Tashkent", true, 42.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("VUV", "VT", "Vanuatu Vatu", "Vanuatu", true, 1.2, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("VES", "Bs.S", "Venezuelan Bolívar", "Venezuela Caracas", true, 0.38, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("VND", "₫", "Vietnamese Đồng", "Vietnam Hanoi Ho Chi Minh", false, 84.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("XOF", "CFA", "West African CFA Franc", "Senegal Ivory Coast Ghana Mali", true, 6.0, CurrencyScaleTier.THOUSAND_UNIT),
            FolioCurrency("YER", "﷼", "Yemeni Rial", "Yemen Sanaa", true, 0.83, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("ZMW", "ZK", "Zambian Kwacha", "Zambia Lusaka", true, 0.27, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("ZWL", "ZWG", "Zimbabwe Gold", "Zimbabwe Harare", true, 0.045, CurrencyScaleTier.MID_UNIT),
            FolioCurrency("FKP", "£", "Falkland Islands Pound", "Falkland Islands", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("GGP", "£", "Guernsey Pound", "Guernsey", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("IMP", "£", "Manx Pound", "Isle of Man", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("JEP", "£", "Jersey Pound", "Jersey", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("SHP", "£", "Saint Helena Pound", "Saint Helena", false, 0.008, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("STN", "Db", "São Tomé & Príncipe Dobra", "Sao Tome Principe", true, 0.23, CurrencyScaleTier.HUNDRED_UNIT),
            FolioCurrency("ANG", "ƒ", "Netherlands Antillean Guilder", "Curacao Sint Maarten", false, 0.018, CurrencyScaleTier.MAJOR_UNIT),
            FolioCurrency("KPW", "₩", "North Korean Won", "North Korea", false, 3.0, CurrencyScaleTier.THOUSAND_UNIT)
        )

        private val byCode: Map<String, FolioCurrency> = entries.associateBy { it.code }

        val nonPopularSorted: List<FolioCurrency> = entries
            .filter { item -> popular.none { it.code == item.code } }
            .sortedBy { it.displayName }

        fun fromCode(code: String?): FolioCurrency =
            if (code == null) LKR else byCode[code.uppercase()] ?: LKR

        fun search(query: String): List<FolioCurrency> {
            val q = query.trim()
            if (q.isEmpty()) return entries
            return entries.filter { currency ->
                currency.code.contains(q, ignoreCase = true) ||
                    currency.displayName.contains(q, ignoreCase = true) ||
                    currency.symbol.contains(q, ignoreCase = true) ||
                    currency.regionKeywords.contains(q, ignoreCase = true)
            }
        }
    }
}
