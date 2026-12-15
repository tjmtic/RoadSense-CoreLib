package com.abyxcz.roadsense.core.layer

import com.abyxcz.roadsense.core.geo.LatLon
import com.abyxcz.roadsense.core.street.PavementGrade
import com.abyxcz.roadsense.core.street.StreetSection
import com.abyxcz.roadsense.core.street.StreetsLaParser
import kotlin.test.Test
import kotlin.test.assertEquals

class HighInjuryNetworkTest {
    // Real lines of the 2024 High Injury Network (vehicle layer) for Olympic Blvd and Western Ave,
    // trimmed to their points within 400 m of where the two meet.
    private val network =
        HighInjuryNetwork.parse(
            """
            {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.304906467647,34.0526049789231],[-118.305241582522,34.0526033317919],[-118.305777997165,34.0526008000636],[-118.306330825978,34.0525981882558],[-118.306649066066,34.0526125154943],[-118.307430380917,34.0526476865352],[-118.307519467056,34.0526472433461],[-118.308390995282,34.0526429049939],[-118.309065033225,34.052639545557],[-118.309262526807,34.0526394772009],[-118.310134070936,34.052639170499],[-118.310136517672,34.0526391696246],[-118.311005615165,34.0526388863557],[-118.311159968645,34.0526388358357],[-118.311877159298,34.0526385715814],[-118.312183883044,34.0526384570153],[-118.312748656791,34.0526324393643],[-118.312878036418,34.0526310602586],[-118.313305764974,34.052614472027]]},"properties":{"OBJECTID":377,"str_name":"OLYMPIC BLVD","hin_mode":"Vehicle"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309053467614,34.0494064612233],[-118.309054069471,34.0495746800494],[-118.309055326721,34.049926488681],[-118.309056663478,34.0503001123749],[-118.309058555016,34.0508289089696],[-118.309059257526,34.0510255438244],[-118.309061782228,34.0517324832611],[-118.309061848373,34.0517509762092],[-118.309064449013,34.0524764085944],[-118.309065033225,34.052639545557],[-118.309067044279,34.0532018401171],[-118.309068277691,34.0535465799616],[-118.309069399512,34.0538578840905],[-118.309069648258,34.0539272725442],[-118.309071496652,34.0544431729307],[-118.30907225228,34.0546527040948],[-118.309074869347,34.0553781365384],[-118.309076575685,34.055851168587],[-118.30907748321,34.0561035690152]]},"properties":{"OBJECTID":581,"str_name":"WESTERN AVE","hin_mode":"Vehicle"}}
            ]}
            """
        )

    // Real StreetsLA sections at that corner.
    private val sections =
        StreetsLaParser.parse(
            """
            {"type":"FeatureCollection","features":[
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.310136563232,34.0526391884399]]},"properties":{"SECT_ID":"4044400","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"WESTERN AV","ST_TO":"MANHATTAN PL","PCI_STATUS":"Poor","ST_LENGTH":310,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.307430426476,34.0526477053514],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"4044300","ST_DIR":"W","ST_NAME":"OLYMPIC BL","ST_TYPE":"SE","ST_FROM":"OXFORD AV","ST_TO":"WESTERN AV","PCI_STATUS":"Poor","ST_LENGTH":495,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309068323251,34.0535465987773],[-118.309065078785,34.0526395643726]]},"properties":{"SECT_ID":"5890400","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"MONETTE PL","ST_TO":"OLYMPIC BL","PCI_STATUS":"Fair","ST_LENGTH":315,"ST_SURFACE":"AS"}},
            {"type":"Feature","geometry":{"type":"LineString","coordinates":[[-118.309065078785,34.0526395643726],[-118.309061827787,34.0517325020768]]},"properties":{"SECT_ID":"5890500","ST_DIR":"S","ST_NAME":"WESTERN AV","ST_TYPE":"SE","ST_FROM":"OLYMPIC BL","ST_TO":"CONNECTICUT ST","PCI_STATUS":"Poor","ST_LENGTH":325,"ST_SURFACE":"AS"}}
            ]}
            """
        )

    @Test
    fun longNamesAreNormalized() {
        assertEquals(listOf("OLYMPIC BL", "WESTERN AV"), network.map { it.street })
    }

    @Test
    fun sectionsAlongANetworkStreetAreOnIt() {
        assertEquals(
            setOf("4044400", "4044300", "5890400", "5890500"),
            HighInjuryNetwork.sectionsOn(sections, network),
        )
    }

    @Test
    fun aSectionNearANetworkLineButOnAnotherStreetIsNotOnIt() {
        // Made up: a short street running beside Olympic, 5 m north of it.
        val beside =
            StreetSection(
                "x",
                "BESIDE ST",
                "A ST",
                "B ST",
                PavementGrade.GOOD,
                listOf(LatLon(34.052685, -118.3092), LatLon(34.052685, -118.3096)),
            )
        assertEquals(emptySet(), HighInjuryNetwork.sectionsOn(listOf(beside), network))
    }

    @Test
    fun aSectionOfANetworkStreetFarFromItsLineIsNotOnIt() {
        val olympic = sections.first { it.id == "4044400" }
        val moved =
            olympic.copy(
                points = olympic.points.map { LatLon(it.lat + 0.001, it.lon) }
            ) // ~111 m north
        assertEquals(emptySet(), HighInjuryNetwork.sectionsOn(listOf(moved), network))
    }
}
