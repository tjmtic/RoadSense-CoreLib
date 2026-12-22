package com.abyxcz.roadsense.core.crash

import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CcrsParserTest {
    // Real LAPD (NCIC 1942) records from CCRS "Crashes_2026" via data.ca.gov datastore_search.
    private val real =
        """
        {"help":"","success":true,"result":{"records":[
        {"_id":141,"Collision Id":5027171,"Crash Date Time":"2026-01-16T07:40:00.000","PrimaryRoad":"LIVONIA AVE","SecondaryRoad":"PICKFORD ST.","SecondaryDirection":"S","SecondaryDistance":147,"SecondaryUnitOfMeasure":"F","Collision Type Description":"SIDE SWIPE","NumberInjured":0,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":null,"NCIC Code":"1942"},
        {"_id":142,"Collision Id":5027170,"Crash Date Time":"2026-01-16T12:10:00.000","PrimaryRoad":"HIGHLAND AVE","SecondaryRoad":"MELOROSE AVE","SecondaryDirection":"S","SecondaryDistance":352,"SecondaryUnitOfMeasure":"F","Collision Type Description":"REAR END","NumberInjured":0,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":null,"NCIC Code":"1942"},
        {"_id":151,"Collision Id":5027161,"Crash Date Time":"2026-01-16T22:24:00.000","PrimaryRoad":"COUNTRY CLUB DR","SecondaryRoad":"MANHATTAN PLACE","SecondaryDirection":null,"SecondaryDistance":null,"SecondaryUnitOfMeasure":null,"Collision Type Description":"BROADSIDE","NumberInjured":0,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":null,"NCIC Code":"1942"},
        {"_id":183,"Collision Id":5027120,"Crash Date Time":"2026-01-17T14:50:00.000","PrimaryRoad":"BUNDY DR","SecondaryRoad":"NATIONAL BLVD","SecondaryDirection":"N","SecondaryDistance":200,"SecondaryUnitOfMeasure":"F","Collision Type Description":"SIDE SWIPE","NumberInjured":2,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":null,"NCIC Code":"1942"},
        {"_id":326,"Collision Id":5026939,"Crash Date Time":"2026-01-11T01:15:00.000","PrimaryRoad":"OLYMPIC BLVD","SecondaryRoad":"WESTERN AVE.","SecondaryDirection":"E","SecondaryDistance":50,"SecondaryUnitOfMeasure":"F","Collision Type Description":"REAR END","NumberInjured":2,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":"F","NCIC Code":"1942"},
        {"_id":2838,"Collision Id":5022187,"Crash Date Time":"2026-01-19T01:05:00.000","PrimaryRoad":"LA CIENEJA BLVD","SecondaryRoad":"SAN VICENTE BLVD","SecondaryDirection":null,"SecondaryDistance":null,"SecondaryUnitOfMeasure":null,"Collision Type Description":"VEHICLE/PEDESTRAIN","NumberInjured":0,"NumberKilled":1,"Latitude":null,"Longitude":null,"HitRun":null,"NCIC Code":"1942"}
        ]}}
        """

    // Not real: a made-up record for the cases the sample above lacks (a point, miles, nulls).
    private val synthetic =
        """
        {"success":true,"result":{"records":[
        {"_id":1,"Collision Id":9000001,"Crash Date Time":"2026-02-01T18:05:00.000","PrimaryRoad":"WESTERN AVE","SecondaryRoad":"","SecondaryDirection":"N","SecondaryDistance":2,"SecondaryUnitOfMeasure":"M","Collision Type Description":"OTHER","NumberInjured":null,"NumberKilled":null,"Latitude":34.0571,"Longitude":-118.3091,"HitRun":"M","NCIC Code":"1942"},
        {"_id":2,"Collision Id":null,"Crash Date Time":"2026-02-01T18:05:00.000"},
        {"_id":3,"Collision Id":9000003,"Crash Date Time":null}
        ]}}
        """

    @Test
    fun realRecordsKeepTheirFields() {
        val crashes = CcrsParser.parse(real)
        assertEquals(6, crashes.size)
        val first = crashes[0]
        assertEquals("5027171", first.id)
        assertEquals("2026-01-16T07:40", first.occurredAt)
        assertEquals("LIVONIA AV", first.primaryRoad)
        assertEquals("PICKFORD ST", first.secondaryRoad)
        assertEquals(CrashOffset(Compass.S, 147), first.offset)
        assertEquals("SIDE SWIPE", first.collisionType)
        assertEquals(false, first.hitAndRun)
        assertNull(first.reported)
    }

    @Test
    fun noOffsetWhenTheReportGivesNone() {
        val crash = CcrsParser.parse(real).single { it.id == "5027161" }
        assertEquals("MANHATTAN PL", crash.secondaryRoad)
        assertNull(crash.offset)
    }

    @Test
    fun injuriesDeathsAndHitAndRunAreKept() {
        val crashes = CcrsParser.parse(real).associateBy { it.id }
        assertEquals(2, crashes.getValue("5027120").injured)
        assertEquals(true, crashes.getValue("5026939").hitAndRun)
        assertEquals(1, crashes.getValue("5022187").killed)
        assertEquals("VEHICLE/PEDESTRAIN", crashes.getValue("5022187").collisionType)
    }

    @Test
    fun reportedPointNullsAndOtherUnits() {
        val crash = CcrsParser.parse(synthetic).single()
        assertEquals("9000001", crash.id)
        assertEquals(LatLon(34.0571, -118.3091), crash.reported)
        assertNull(crash.offset) // miles are not used
        assertEquals("", crash.secondaryRoad)
        assertEquals(0, crash.injured)
        assertEquals(true, crash.hitAndRun)
    }

    @Test
    fun aDecimalDistanceIsRoundedToTheFoot() {
        // Real (CCRS 2026, LAPD): one of the 29 LAPD records in 2024-2026 with a decimal distance.
        val page =
            """{"success":true,"result":{"records":[{"Collision Id":5043356,""" +
                """"Crash Date Time":"2026-01-30T22:30:00.000","PrimaryRoad":"9353 VAN NUYS BLVD.",""" +
                """"SecondaryRoad":"VINCENNES ST.","SecondaryDirection":"N","SecondaryDistance":75.93,""" +
                """"SecondaryUnitOfMeasure":"F","Collision Type Description":"REAR END",""" +
                """"NumberInjured":0,"NumberKilled":0,"Latitude":null,"Longitude":null,"HitRun":null}]}}"""
        val crash = CcrsParser.parse(page).single()
        assertEquals(CrashOffset(Compass.N, 76), crash.offset)
    }

    @Test
    fun compassCodes() {
        assertEquals(Compass.W, Compass.of(" w "))
        assertNull(Compass.of("NE"))
        assertNull(Compass.of(null))
    }
}
