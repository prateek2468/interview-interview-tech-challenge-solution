package org.lotlinx.interview.handlers.impl;

import io.vertx.core.*;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.WebClient;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.lotlinx.interview.handlers.interfaces.openWeatherHandler;
import org.lotlinx.interview.util.WebClientHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

public class OpenWeatherHandlerImpl implements openWeatherHandler {
  private static Logger log = LoggerFactory.getLogger(OpenWeatherHandlerImpl.class);
  private Vertx vertx;
  private WebClientHelper http;

  public OpenWeatherHandlerImpl(Vertx vertx) {
    this.vertx = vertx;
    this.http = new WebClientHelper();
  }

  String host = "api.openweathermap.org";
  String url = "/data/2.5/air_pollution";
  String appId = "a915d8a317793b5c54fe6d96a834e33c";

  @Override
  public Mono<JsonObject> GetCurrentAirPollution(double LAT, double LONG)
      throws InterruptedException {
    // JsonObject response = new JsonObject();

    // MultiMap queryParams = MultiMap.caseInsensitiveMultiMap();
    // queryParams.add("lat", String.valueOf(LAT));
    // queryParams.add("lon", String.valueOf(LONG));
    // queryParams.add("appId", appId);
    // Thread.sleep(GLOBAL_SLEEP_TIME);

    // return Mono.create(
    // sink -> {
    // try {
    // WebClientHelper.sendHttpRequest(
    // HttpMethod.GET,
    // host,
    // url,
    // response,
    // MultiMap.caseInsensitiveMultiMap(),
    // queryParams,
    // vertx,
    // ar -> {
    // if (ar.succeeded()) {
    // sink.success(ar.result());
    // } else {
    // sink.error(ar.cause());
    // }
    // });
    // } catch (InterruptedException e) {
    // throw new RuntimeException(e);
    // }
    // });

    MultiMap queryParams = MultiMap.caseInsensitiveMultiMap();
    queryParams.add("lat", String.valueOf(LAT));
    queryParams.add("lon", String.valueOf(LONG));
    queryParams.add("appid", appId); // <- corrected key

    MultiMap headers = MultiMap.caseInsensitiveMultiMap();

    return Mono.create(
        sink -> {
          try {
            WebClientHelper.sendHttpRequest(
                HttpMethod.GET,
                host,
                url,
                new JsonObject(),
                MultiMap.caseInsensitiveMultiMap(),
                queryParams,
                vertx,
                ar -> {
                  if (ar.succeeded()) {
                    sink.success(
                        new JsonObject()
                            .put("query", new JsonObject().put("lat", LAT).put("lon", LONG))
                            .put("data", ar.result()));
                  } else {
                    sink.error(ar.cause());
                  }
                });
          } catch (InterruptedException e) {
            sink.error(e);
          }
        });
  }

  @Override
  public Mono<JsonObject> GetWeatherForCities(List<String> cities) throws InterruptedException {
    long started = System.currentTimeMillis();

    if (cities == null) cities = Collections.emptyList();
    // normalize: trim + distinct (preserve order)
    List<String> order = new ArrayList<>();
    for (String c : cities) {
      if (c == null) continue;
      String t = c.trim();
      if (!t.isEmpty() && !order.contains(t)) order.add(t);
    }

    List<Future> futures = new ArrayList<>();
    for (String city : order) futures.add(fetchCityWeather(city));

    Promise<JsonObject> aggregated = Promise.promise();
    CompositeFuture.join(futures)
        .onComplete(
            done -> {
              JsonArray results = new JsonArray();
              JsonArray errors = new JsonArray();

              for (int i = 0; i < order.size(); i++) {
                String city = order.get(i);
                Future f = futures.get(i);
                if (f.succeeded()) {
                  results.add((JsonObject) f.result());
                } else {
                  String reason = f.cause() != null ? f.cause().getMessage() : "unknown";
                  errors.add(new JsonObject().put("city", city).put("reason", reason));
                }
              }

              long took = System.currentTimeMillis() - started;
              JsonObject meta =
                  new JsonObject()
                      .put("count", order.size())
                      .put("succeeded", results.size())
                      .put("failed", errors.size())
                      .put("took_ms", took)
                      .put("units", "metric");

              aggregated.complete(
                  new JsonObject().put("results", results).put("errors", errors).put("meta", meta));
            });

    return Mono.fromCompletionStage(aggregated.future().toCompletionStage());
  }

  // ---- helpers ----

  private Future<JsonObject> fetchCityWeather(String city) {
    Promise<JsonObject> p = Promise.promise();
    geocode(city)
        .onSuccess(
            coord -> {
              if (coord == null) {
                p.fail("not_found");
                return;
              }
              currentWeather(coord.getDouble("lat"), coord.getDouble("lon"))
                  .onSuccess(
                      w ->
                          p.complete(
                              new JsonObject()
                                  .put("city", city)
                                  .put("coord", coord)
                                  .put("weather", w)))
                  .onFailure(p::fail);
            })
        .onFailure(p::fail);
    return p.future();
  }

  // Use Vert.x WebClient only for geocoding (endpoint returns JSON array)
  private Future<JsonObject> geocode(String city) {
    Promise<JsonObject> p = Promise.promise();
    WebClient client = WebClient.create(vertx);
    client
        .getAbs("https://api.openweathermap.org/geo/1.0/direct")
        .addQueryParam("q", city)
        .addQueryParam("limit", "1")
        .addQueryParam("appid", appId)
        .send(
            ar -> {
              if (ar.failed()) {
                p.fail(ar.cause());
                return;
              }
              try {
                JsonArray arr = ar.result().bodyAsJsonArray();
                if (arr == null || arr.isEmpty()) {
                  p.complete(null);
                  return;
                }
                JsonObject first = arr.getJsonObject(0);
                Double lat = first.getDouble("lat");
                Double lon = first.getDouble("lon");
                if (lat == null || lon == null) {
                  p.complete(null);
                } else {
                  p.complete(new JsonObject().put("lat", lat).put("lon", lon));
                }
              } catch (Exception e) {
                p.fail(e);
              }
            });
    return p.future();
  }

  // For current weather, re-use your WebClientHelper (JSON object endpoint)
  private Future<JsonObject> currentWeather(double lat, double lon) {
    String host = "api.openweathermap.org";
    String url = "/data/2.5/weather";

    MultiMap query = MultiMap.caseInsensitiveMultiMap();
    query.add("lat", Double.toString(lat));
    query.add("lon", Double.toString(lon));
    query.add("units", "metric");
    query.add("appid", appId);

    MultiMap headers = MultiMap.caseInsensitiveMultiMap();

    Promise<JsonObject> p = Promise.promise();
    try {
      http.sendHttpRequest(
          HttpMethod.GET,
          host,
          url,
          new JsonObject(),
          headers,
          query,
          vertx,
          ar -> {
            if (ar.succeeded()) {
              p.complete(ar.result());
            } else {
              p.fail(ar.cause());
            }
          });
    } catch (InterruptedException ie) {
      // propagate failure and reset interrupt flag
      Thread.currentThread().interrupt();
      p.fail(ie);
    }
    return p.future();
  }
}
