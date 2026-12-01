package com.ashtonmodder;

import android.os.Build;

final class DeviceCompatibility {
    static final int MIN_SUPPORTED_API = 15;
    static final int MAX_SUPPORTED_API = 19;

    final String model;
    final String androidVersion;
    final int apiLevel;
    final boolean modelMatches;
    final boolean androidVersionMatches;

    private DeviceCompatibility(
            String model,
            String androidVersion,
            int apiLevel,
            boolean modelMatches,
            boolean androidVersionMatches) {
        this.model = model;
        this.androidVersion = androidVersion;
        this.apiLevel = apiLevel;
        this.modelMatches = modelMatches;
        this.androidVersionMatches = androidVersionMatches;
    }

    static DeviceCompatibility fromDevice() {
        return check(
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT
        );
    }

    static DeviceCompatibility check(String model, String release, int apiLevel) {
        String safeModel = model == null ? "Unknown" : model;
        String safeRelease = release == null ? "Unknown" : release;
        boolean matches = safeModel.toUpperCase().contains("SCH-S738C");
        boolean supportedApi = apiLevel >= MIN_SUPPORTED_API && apiLevel <= MAX_SUPPORTED_API;
        return new DeviceCompatibility(safeModel, safeRelease, apiLevel, matches, supportedApi);
    }

    String modelStatus() {
        return modelMatches
                ? "Model matches SCH-S738C."
                : "Model does not match SCH-S738C. No device action is available.";
    }

    String androidStatus() {
        return androidVersionMatches
                ? "Android API " + apiLevel + " is within the supported API 15–19 range."
                : "Android API " + apiLevel + " is outside the supported API 15–19 range.";
    }
}
