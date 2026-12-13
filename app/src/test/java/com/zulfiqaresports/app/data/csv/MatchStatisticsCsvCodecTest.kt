package com.zulfiqaresports.app.data.csv

import org.junit.Assert.*
import org.junit.Test

class MatchStatisticsCsvCodecTest {
    @Test fun parsesCurrentScoringRows() {
        val csv = "slot_number,player_name,free_fire_uid,kills,elimination_number,booyah\n1,Ali,123456789,8,1,true\n2,Player Two,987654321,5,2,false\n"
        val preview = MatchStatisticsCsvCodec.parse(csv)
        assertTrue(preview.issues.toString(), preview.issues.isEmpty())
        assertEquals(2, preview.rows.size)
        assertEquals(1, preview.rows.first().eliminationNumber)
        assertEquals(true, preview.rows.first().booyah)
    }
    @Test fun rejectsDuplicateEliminationNumbers() {
        val csv = "slot_number,player_name,free_fire_uid,kills,elimination_number,booyah\n1,Alice,12345678,2,3,\n2,Bob,12345679,4,3,\n"
        val preview = MatchStatisticsCsvCodec.parse(csv)
        assertFalse(preview.canApply)
        assertTrue(preview.issues.any { it.message.contains("duplicate", true) })
    }
    @Test fun rejectsInvalidRangesAndNonWinnerBooyah() {
        val csv = "slot_number,player_name,free_fire_uid,kills,elimination_number,booyah\n1,Alice,12345678,1000,50,true\n"
        assertFalse(MatchStatisticsCsvCodec.parse(csv).canApply)
    }
    @Test fun rejectsMultipleBooyahWinners() {
        val csv = "slot_number,player_name,free_fire_uid,kills,elimination_number,booyah\n1,Alice,12345678,5,1,true\n2,Bob,12345679,4,2,true\n"
        assertFalse(MatchStatisticsCsvCodec.parse(csv).canApply)
    }
    @Test fun rejectsMissingHeaders() {
        assertFalse(MatchStatisticsCsvCodec.parse("slot_number,free_fire_uid\n1,12345678\n").canApply)
    }
    @Test fun preservesCsvEscaping() {
        val csv = "slot_number,player_name,free_fire_uid,kills,elimination_number,booyah\r\n1,\"Ali \"\"King\"\"\",12345678,8,1,true\r\n"
        val preview = MatchStatisticsCsvCodec.parse(csv)
        assertTrue(preview.issues.toString(), preview.issues.isEmpty())
        assertEquals("Ali \"King\"", preview.rows.single().playerName)
    }
}
