package com.hotelhub.acceptance;

public record ScenarioResult(String id, String description, String expected, String actual) {
    public boolean passed() {
        return expected.equals(actual);
    }
}
