package com.hotelhub;

import com.hotelhub.acceptance.AcceptanceRunner;
import com.hotelhub.acceptance.ScenarioResult;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AcceptanceTest {
    @Test
    void allTwentyFourAppendixScenariosRunThroughRealServices() {
        var output = new ByteArrayOutputStream();
        var results = new AcceptanceRunner(Main::setup, new PrintStream(output)).runAll();
        assertEquals(List.of("P1", "P2", "P3", "P4", "P5", "Y1", "Y2", "Y3", "R1", "R2", "R3", "R4", "R5",
                "L1", "L2", "L3", "L4", "L5", "L6", "L7", "L8", "U1", "U2", "U3"),
                results.stream().map(ScenarioResult::id).toList());
        assertTrue(results.stream().allMatch(ScenarioResult::passed),
                () -> results.stream().filter(result -> !result.passed()).toList().toString());
        assertTrue(output.toString().contains("Acceptance summary: 24 passed, 0 failed, 24 total."));
    }
}
