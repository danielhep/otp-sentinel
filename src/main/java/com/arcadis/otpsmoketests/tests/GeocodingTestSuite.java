package com.arcadis.otpsmoketests.tests;

import com.arcadis.otpsmoketests.BaseTestSuite;
import com.arcadis.otpsmoketests.geocoding.GeocodingService;
import java.time.ZoneId;

/** Shared coordinate setup for Java suites that resolve locations through Pelias. */
public abstract class GeocodingTestSuite extends BaseTestSuite {

  protected final GeocodingService geocoder;

  protected GeocodingTestSuite(
    String suiteName,
    String baseUrl,
    String peliasBaseUrl,
    double lat,
    double lon,
    ZoneId timeZone
  ) {
    super(suiteName, baseUrl, timeZone);
    this.geocoder =
      GeocodingService
        .builder()
        .peliasBaseUrl(peliasBaseUrl)
        .focusPoint(lat, lon)
        .build();
    initializeCoordinates();
  }

  protected abstract void initializeCoordinates();

  protected static void clearGeocodingCache() {
    GeocodingService.clearGlobalCache();
  }

  protected static int getGeocodingCacheSize() {
    return GeocodingService.getGlobalCacheSize();
  }
}
