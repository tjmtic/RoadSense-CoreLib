package com.abyxcz.roadsense.core.crime

import com.abyxcz.roadsense.core.geo.LatLon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LapdOffenseParserTest {
    // Real rows of LAPD NIBRS Offenses (data.lacity.org k7nn-b2ep), November 2026, trimmed to the
    // fields this parser reads plus a few for context.
    private val real =
        """
        [
        {"caseno":"26211478","uniquenibrno":"26211478_240_0","date_occ":"2026-11-02T16:30:00.000","time_occ":"1630","area_name":"Hollywood           ","nibr_code":"240","nibr_description":"487(D)(1) - PC - F - Grand Theft Auto - GTA  - 240","crime_against":"Property","premis_desc":"Street/Parkway","weapon_desc":null,"hndrdth_lat":"34.098","hndrdth_lon":"-118.3500","status":"40"},
        {"caseno":"26212844","uniquenibrno":"26212844_240_0","date_occ":"2026-11-01T07:19:00.000","time_occ":"0719","area_name":"77th Street         ","nibr_code":"240","nibr_description":"487(D)(1) - PC - F - Grand Theft Auto - GTA  - 240","crime_against":"Property","premis_desc":"Street/Parkway","weapon_desc":null,"hndrdth_lat":"33.9746","hndrdth_lon":"-118.3046","status":"16"},
        {"caseno":"26214287","uniquenibrno":"26214287_13A_0","date_occ":"2026-11-01T00:55:00.000","time_occ":"0055","area_name":"Hollywood           ","nibr_code":"13A","nibr_description":"245(A)(1) - PC - F - ADW w/Deadly Weapon - (Agg Assault Non-Firearm) - 13A","crime_against":"Person","premis_desc":"Parking Lot / Garage / Drop Lot","weapon_desc":"Bodily Force - Personal Weapons (hands, feet, teeth, etc.), Glass Bottle","hndrdth_lat":"34.1016","hndrdth_lon":"-118.3310","status":"1"},
        {"caseno":"26214298","uniquenibrno":"26214298_240_0","date_occ":"2026-11-01T01:00:00.000","time_occ":"0100","area_name":"N Hollywood         ","nibr_code":"240","nibr_description":"487(D)(1) - PC - F - Grand Theft Auto - GTA  - 240","crime_against":"Property","premis_desc":"Street/Parkway","weapon_desc":null,"hndrdth_lat":"34.2005","hndrdth_lon":"-118.3965","status":"40"},
        {"caseno":"26214324","uniquenibrno":"26214324_13A_0","date_occ":"2026-11-01T01:50:00.000","time_occ":"0150","area_name":"Hollywood           ","nibr_code":"13A","nibr_description":"245(A)(1) - PC - F - ADW w/Deadly Weapon - (Agg Assault Non-Firearm) - 13A","crime_against":"Person","premis_desc":"Street/Parkway","weapon_desc":"Motor Vehicle (When Used As Weapon)","hndrdth_lat":"34.0907","hndrdth_lon":"-118.3157","status":"1"},
        {"caseno":"26214337","uniquenibrno":"26214337_13A_0","date_occ":"2026-11-01T01:30:00.000","time_occ":"0130","area_name":"Wilshire            ","nibr_code":"13A","nibr_description":"245(A)(1) - PC - F - ADW w/Deadly Weapon - (Agg Assault Non-Firearm) - 13A","crime_against":"Person","premis_desc":"Parking Lot / Garage / Drop Lot","weapon_desc":"Glass Bottle","hndrdth_lat":"34.0834","hndrdth_lon":"-118.3765","status":"1"}
        ]
        """

    @Test
    fun realRowsBecomeIncidents() {
        val incidents = LapdOffenseParser.parse(real)
        assertEquals(6, incidents.size)
        val first = incidents[0]
        assertEquals("26211478_240_0", first.id)
        assertEquals("2026-11-02T16:30", first.occurredAt)
        assertEquals(CrimeKind.VEHICLE_THEFT, first.kind)
        assertEquals("Street/Parkway", first.place)
        assertEquals(LatLon(34.098, -118.35), first.point)
        assertEquals(CrimeKind.ASSAULT, incidents[2].kind)
        assertEquals("2026-11-01T00:55", incidents[2].occurredAt)
        assertEquals("Parking Lot / Garage / Drop Lot", incidents[2].place)
    }

    // Not real: rows made up to show what is dropped.
    @Test
    fun rowsThatAreNotDriverRelevantAreDropped() {
        val rows =
            """
            [
            {"uniquenibrno":"a","date_occ":"2026-11-01T00:00:00.000","time_occ":"0930","nibr_code":"23C","premis_desc":"Street/Parkway","hndrdth_lat":"34.1","hndrdth_lon":"-118.3"},
            {"uniquenibrno":"b","date_occ":"2026-11-01T00:00:00.000","time_occ":"0930","nibr_code":"240","premis_desc":"Single Family Home","hndrdth_lat":"34.1","hndrdth_lon":"-118.3"},
            {"uniquenibrno":"c","date_occ":"1800-01-06T00:00:00.000","time_occ":"0930","nibr_code":"240","premis_desc":"Street/Parkway","hndrdth_lat":"34.1","hndrdth_lon":"-118.3"},
            {"uniquenibrno":"d","date_occ":"2026-11-01T00:00:00.000","time_occ":"0930","nibr_code":"120","premis_desc":"Sidewalk","hndrdth_lat":"0","hndrdth_lon":"0"},
            {"uniquenibrno":"e","date_occ":"2026-11-01T00:00:00.000","time_occ":"5","nibr_code":"23F","premis_desc":"Alley","hndrdth_lat":"34.1","hndrdth_lon":"-118.3"}
            ]
            """
        val kept = LapdOffenseParser.parse(rows)
        assertEquals(listOf("e"), kept.map { it.id })
        assertEquals("2026-11-01T00:05", kept.single().occurredAt) // "5" is 00:05
    }

    @Test
    fun codesMapToKinds() {
        assertEquals(CrimeKind.FROM_VEHICLE, CrimeKind.of("23f"))
        assertEquals(CrimeKind.FROM_VEHICLE, CrimeKind.of("23G"))
        assertEquals(CrimeKind.ROBBERY, CrimeKind.of(" 120 "))
        assertNull(CrimeKind.of("26F")) // identity theft
        assertNull(CrimeKind.of(null))
    }
}
