package com.proflane.app.data

import androidx.annotation.DrawableRes
import com.proflane.app.R
import org.json.JSONArray
import org.json.JSONObject

enum class VehicleStatus(val label: String) {
    Clean("Clean"),
    ServiceDue("Service Due"),
}

enum class RowTone { Neutral, Success, Warning, Error }

data class ReportRow(
    val label: String,
    val value: String,
    val tone: RowTone = RowTone.Neutral,
)

data class Vehicle(
    val name: String,
    val vin: String,
    val miles: String,
    val score: Int,
    val price: String,
    val threeYearCost: String,
    val recentNote: String,
    val status: VehicleStatus,
    @DrawableRes val image: Int,
    val salesPerson: String = "",
    val history: List<ReportRow> = emptyList(),
    val condition: List<ReportRow> = emptyList(),
    val costs: List<ReportRow> = emptyList(),
    val engine: String = "",
    val bodyClass: String = "",
    val fuel: String = "",
    val drive: String = "",
    val plant: String = "",
)

/** Android's org.json returns the string "null" for JSON null, so guard every read. */
internal fun JSONObject.text(key: String): String = optString(key).let { if (it == "null") "" else it }

private fun imageFor(key: String?): Int = when (key) {
    "cx5" -> R.drawable.car_cx5
    "civic" -> R.drawable.car_civic
    "rav4" -> R.drawable.car_rav4
    else -> R.drawable.car_cx5
}

private fun rows(array: JSONArray?): List<ReportRow> {
    if (array == null) return emptyList()
    val out = mutableListOf<ReportRow>()
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i) ?: continue
        out += ReportRow(
            label = item.text("label"),
            value = item.text("value"),
            tone = when (item.text("tone")) {
                "success" -> RowTone.Success
                "warning" -> RowTone.Warning
                "error" -> RowTone.Error
                else -> RowTone.Neutral
            },
        )
    }
    return out
}

/** A listing card: marketplace rows and saved rows have no report detail rows. */
fun vehicleFromListing(json: JSONObject): Vehicle = Vehicle(
    name = json.text("name"),
    vin = json.text("vin"),
    miles = json.text("milesLabel"),
    score = json.optInt("score"),
    price = json.text("priceLabel"),
    threeYearCost = json.text("threeYearCost"),
    recentNote = json.text("recentNote"),
    status = if (json.text("status") == "Clean") VehicleStatus.Clean else VehicleStatus.ServiceDue,
    image = imageFor(json.text("imageKey")),
    salesPerson = json.text("seller"),
)

/** Full verification report returned by /api/vin/verify and /api/scans/:id. */
fun vehicleFromReport(json: JSONObject): Vehicle = Vehicle(
    name = json.text("name"),
    vin = json.text("vin"),
    miles = json.text("milesLabel"),
    score = json.optInt("score"),
    price = json.text("priceLabel"),
    threeYearCost = json.text("threeYearCostLabel"),
    recentNote = json.text("recentNote"),
    status = if (json.text("status") == "Clean") VehicleStatus.Clean else VehicleStatus.ServiceDue,
    image = imageFor(json.text("imageKey")),
    history = rows(json.optJSONArray("history")),
    condition = rows(json.optJSONArray("condition")),
    costs = rows(json.optJSONArray("costs")),
    engine = json.text("engine"),
    bodyClass = json.text("bodyClass"),
    fuel = json.text("fuel"),
    drive = json.text("drive"),
    plant = json.text("plant"),
)

/** Sample content from the Proflane design screens. Used when the API is offline. */
object SampleVehicles {

    private val cx5History = listOf(
        ReportRow("Title status", "Clean", RowTone.Success),
        ReportRow("Previous owners", "2 private"),
        ReportRow("Accidents", "0 reported", RowTone.Success),
        ReportRow("Odometer", "Verified · 38,420 mi"),
        ReportRow("Service records", "7 dealer visits"),
    )
    private val cx5Condition = listOf(
        ReportRow("Overall score", "94 / 100"),
        ReportRow("Chassis & frame", "Unaltered"),
        ReportRow("Paint depth", "Original · 4.2 mil"),
        ReportRow("Open recalls", "0 active", RowTone.Success),
    )
    private val cx5Costs = listOf(
        ReportRow("Next 12 months", "$640 est."),
        ReportRow("3-year forecast", "$2,180 est."),
        ReportRow("Upcoming wear", "Front brakes (~8k mi)"),
        ReportRow("Trap risk", "Low", RowTone.Success),
    )

    val cx5 = Vehicle(
        name = "2021 Mazda CX-5",
        vin = "JM3KFBCM5M0148291",
        miles = "38,420 mi",
        score = 94,
        price = "$22,400",
        threeYearCost = "$2,180",
        recentNote = "Est. $640/yr",
        status = VehicleStatus.Clean,
        image = R.drawable.car_cx5,
        salesPerson = "Northgate Motors",
        history = cx5History,
        condition = cx5Condition,
        costs = cx5Costs,
    )

    val civic = Vehicle(
        name = "2020 Honda Civic",
        vin = "2HGFC2F69LH519034",
        miles = "52,180 mi",
        score = 86,
        price = "$18,750",
        threeYearCost = "$2,710",
        recentNote = "Brakes due",
        status = VehicleStatus.ServiceDue,
        image = R.drawable.car_civic,
        salesPerson = "Lakeside Cars",
        history = listOf(
            ReportRow("Title status", "Clean", RowTone.Success),
            ReportRow("Previous owners", "3 private"),
            ReportRow("Accidents", "1 reported", RowTone.Error),
            ReportRow("Odometer", "Verified · 52,180 mi"),
            ReportRow("Service records", "5 dealer visits"),
        ),
        condition = listOf(
            ReportRow("Overall score", "86 / 100"),
            ReportRow("Chassis & frame", "Unaltered"),
            ReportRow("Paint depth", "Original · 4.0 mil"),
            ReportRow("Open recalls", "1 active", RowTone.Warning),
        ),
        costs = listOf(
            ReportRow("Next 12 months", "$820 est."),
            ReportRow("3-year forecast", "$2,710 est."),
            ReportRow("Upcoming wear", "Front brakes (~8k mi)"),
            ReportRow("Trap risk", "Medium", RowTone.Warning),
        ),
    )

    val rav4 = Vehicle(
        name = "2019 Toyota RAV4",
        vin = "2T3P1RFV8KW034812",
        miles = "44,900 mi",
        score = 91,
        price = "$24,900",
        threeYearCost = "$1,530",
        recentNote = "Est. $510/yr",
        status = VehicleStatus.Clean,
        image = R.drawable.car_rav4,
        salesPerson = "Cedar Auto Group",
        history = cx5History.map { row ->
            if (row.label == "Odometer") row.copy(value = "Verified · 44,900 mi") else row
        },
        condition = cx5Condition.map { row ->
            if (row.label == "Overall score") row.copy(value = "91 / 100") else row
        },
        costs = cx5Costs.map { row ->
            when (row.label) {
                "Next 12 months" -> row.copy(value = "$510 est.")
                "3-year forecast" -> row.copy(value = "$1,530 est.")
                else -> row
            }
        },
    )

    val marketplace = listOf(cx5, rav4, civic)

    val saved = listOf(cx5, civic, rav4)

    val fallback = cx5
}
