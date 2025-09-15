package org.lotlinx.interview.handlers.interfaces;

import io.vertx.core.json.JsonObject;
import java.util.List;
import reactor.core.publisher.Mono;

public interface openWeatherHandler {
  Mono<JsonObject> GetCurrentAirPollution(double latitude, double longitude)
      throws InterruptedException;

  Mono<JsonObject> GetWeatherForCities(List<String> cities) throws InterruptedException;
}
