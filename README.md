# MotorRepairs (`v1.0`)

Fast, ad-free UK Petrol/Diesel forecourt finder, EV public charger locator, and live UK Home EV tariff tracker built with Kotlin & Jetpack Compose.

## What's New in `v1.0`
* **Live UK Home EV Tariffs (`🏠 Home EV`):** Streams real-time half-hourly import rates from Octopus Energy's public REST API mapped automatically to your UK postcode's DNO region (e.g., `NN1` → East Midlands), alongside sorted smart EV tariffs from **E.ON Next Drive (`6.7p/kWh`)**, **Intelligent Octopus Go (`7.0p/kWh`)**, **OVO Charge Anytime (`7.0p/kWh`)**, **British Gas (`7.9p/kWh`)**, **EDF GoElectric (`8.0p/kWh`)**, and **Ofgem Price Cap (`24.5p/kWh`)**.
* **Stacked Petrol & Diesel Breakdown:** Displays **Petrol (E10)** and **Diesel (B7)** on clean separate lines inside every forecourt card.
* **50L Tank Savings & Red Extra-Cost Alerts:** Highlights cheaper stations in gold and above-average stations in bright red (`💸 Costs ~£X.XX MORE on a 50L tank vs local avg`).
* **Single-Line Postcode Search (`NN1, MK1`):** Clears the hint text immediately on focus.
* **Public EV Chargers (23 UK Networks):** Rapid (`≥50kW`) and `<30kW` destination chargers with Allstar & bp pulse filters and live bay availability.
* **7-Day Free Trial + £3.00 One-Time Pro Unlock:** Zero ads and built-in 1-tap GitHub Releases auto-updater.
