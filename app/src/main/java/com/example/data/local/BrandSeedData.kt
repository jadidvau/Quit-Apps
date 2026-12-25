package com.example.data.local

import java.util.Locale

/**
 * Pre-seeded Bangladesh cigarette catalog using exact default retail prices (BDT/stick).
 * Fully editable by the user in Settings -> Cigarette Brands.
 */
object BrandSeedData {
    val defaultBrands: List<CigaretteBrandEntity> = listOf(
        // Ultra-High / Premium Tier (৳23/stick = ৳460/20)
        CigaretteBrandEntity(name = "Benson & Hedges Blue Gold", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Benson & Hedges Special Filter", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Benson & Hedges Switch", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Benson & Hedges Platinum", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Marlboro Red", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Marlboro Gold", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),
        CigaretteBrandEntity(name = "Marlboro Advance", tier = "ULTRA_HIGH", pricePerStickBdt = 23.0, packSize = 20),

        // High Tier (৳15/stick = ৳300/20)
        CigaretteBrandEntity(name = "Gold Leaf (John Player)", tier = "HIGH", pricePerStickBdt = 15.0, packSize = 20),

        // Medium Tier (৳10–৳12/stick)
        CigaretteBrandEntity(name = "John Player", tier = "MEDIUM", pricePerStickBdt = 12.0, packSize = 20),
        CigaretteBrandEntity(name = "Star", tier = "MEDIUM", pricePerStickBdt = 12.0, packSize = 20),
        CigaretteBrandEntity(name = "Lucky Strike", tier = "MEDIUM", pricePerStickBdt = 10.0, packSize = 20),

        // Low Tier (৳7–৳8/stick)
        CigaretteBrandEntity(name = "Derby", tier = "LOW", pricePerStickBdt = 8.0, packSize = 20),
        CigaretteBrandEntity(name = "Pilot", tier = "LOW", pricePerStickBdt = 8.0, packSize = 20),
        CigaretteBrandEntity(name = "Hollywood", tier = "LOW", pricePerStickBdt = 8.0, packSize = 20),
        CigaretteBrandEntity(name = "Navy", tier = "LOW", pricePerStickBdt = 7.0, packSize = 20),
        CigaretteBrandEntity(name = "Royals", tier = "LOW", pricePerStickBdt = 7.0, packSize = 20),
        CigaretteBrandEntity(name = "Sheikh", tier = "LOW", pricePerStickBdt = 7.0, packSize = 20),
    )

    fun normalizeName(name: String): String = name.trim().lowercase(Locale.ROOT)

    fun canonicalMatchFor(brandName: String): CigaretteBrandEntity? {
        val norm = normalizeName(brandName)
        return defaultBrands.firstOrNull { normalizeName(it.name) == norm }
    }
}
