package org.lotlinx.interview;

import static org.lotlinx.interview.handlers.impl.MainVerticleHandler.getQueryParameterDouble;

import io.vertx.core.AbstractVerticle;
import io.vertx.core.Promise;
import io.vertx.core.Vertx;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.core.json.Json;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.Router;
import java.util.List;
import org.lotlinx.interview.handlers.impl.MainVerticleHandler;
import org.lotlinx.interview.handlers.impl.OpenWeatherHandlerImpl;
import org.lotlinx.interview.handlers.interfaces.openWeatherHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MainVerticle extends AbstractVerticle {
  private static Logger log = LoggerFactory.getLogger(MainVerticle.class);

  @Override
  public void start(Promise<Void> startPromise) {
    // Create a Router to handle requests
    Router router = Router.router(vertx);
    openWeatherHandler openWeatherHandler = new OpenWeatherHandlerImpl(vertx);
    String responseString;

    // Define a route for the "/hello" endpoint
    router
        .get("/hello")
        .handler(
            routingContext -> {
              log.info("Handler received request: " + routingContext.request().path());
              HttpServerResponse response = routingContext.response();
              response.putHeader("content-type", "text/plain");
              response.end("Hello from Lotlinx!");
            });
    // Define a route for the "/getCurrentAirPollution" endpoint
    router
        .get("/getCurrentAirPollution")
        .handler(
            routingContext -> {
              log.info(
                  "Handler received request: {} with Params: {}",
                  routingContext.request().path(),
                  routingContext.request().params());
              double latitude = getQueryParameterDouble("latitude", routingContext);
              double longitude = getQueryParameterDouble("longitude", routingContext);
              if (latitude == -1.0 || longitude == -1.0) {
                routingContext
                    .response()
                    .setStatusCode(400)
                    .end("Missing or invalid latitude/longitude");
                return;
              }

              try {
                openWeatherHandler
                    .GetCurrentAirPollution(latitude, longitude)
                    .subscribe(
                        result -> {
                          HttpServerResponse response = routingContext.response();
                          response.putHeader("content-type", "application/json");
                          response.end(Json.encodePrettily(result));
                        },
                        error -> {
                          log.error("Error while processing request", error);
                          HttpServerResponse response = routingContext.response();
                          response.setStatusCode(500);
                          response.end(new JsonObject().put("error", error.getMessage()).encode());
                        });
              } catch (InterruptedException e) {
                throw new RuntimeException(e);
              }
            });

    // GET /weather/current? cities=Winnipeg,Toronto
    router
        .get("/weather/current")
        .handler(
            routingContext -> {
              List<String> cities =
                  MainVerticleHandler.getQueryParamMultiOrCSV("cities", routingContext);
              if (cities.isEmpty()) {
                routingContext
                    .response()
                    .setStatusCode(400)
                    .putHeader("content-type", "application/json")
                    .end(
                        new JsonObject()
                            .put("error", "Provide cities=City1,City2 or repeat cities parameter")
                            .encode());
                return;
              }
              try {
                log.info("Cities List :-" + cities);
                openWeatherHandler
                    .GetWeatherForCities(cities)
                    .subscribe(
                        result ->
                            routingContext
                                .response()
                                .putHeader("content-type", "application/json")
                                .end(Json.encodePrettily(result)),
                        err ->
                            routingContext
                                .response()
                                .setStatusCode(502)
                                .putHeader("content-type", "application/json")
                                .end(new JsonObject().put("error", err.getMessage()).encode()));
              } catch (InterruptedException e) {
                routingContext.response().setStatusCode(502).end("Interrupted");
              }
            });

    // POST /weather/current with JSON array of city names
    // Future Feature

    router
        .post("/weather/current")
        .handler(
            routingContext -> {
              JsonArray arr;
              try {
                arr = routingContext.body().asJsonArray();
              } catch (Exception e) {
                routingContext
                    .response()
                    .setStatusCode(400)
                    .putHeader("content-type", "application/json")
                    .end(
                        new JsonObject()
                            .put("error", "Body must be a Json array of city names ")
                            .encode());
                return;
              }

              List<String> cities =
                  arr.stream()
                      .filter(c -> c instanceof String)
                      .map(v -> ((String) v).trim())
                      .filter(c -> !c.isEmpty())
                      .distinct()
                      .toList();

              if (cities.isEmpty()) {
                routingContext
                    .response()
                    .setStatusCode(400)
                    .putHeader("content-type", "application/json")
                    .end(
                        new JsonObject()
                            .put("error", "Provide a non-empty Json array of city names")
                            .encode());
                return;
              }
              try {
                openWeatherHandler
                    .GetWeatherForCities(cities)
                    .subscribe(
                        result ->
                            routingContext
                                .response()
                                .putHeader("content-type", "application/json")
                                .end(Json.encodePrettily(result)),
                        err ->
                            routingContext
                                .response()
                                .setStatusCode(502)
                                .putHeader("content-type", "application/json")
                                .end(new JsonObject().put("error", err.getMessage()).encode()));
              } catch (InterruptedException e) {
                routingContext.response().setStatusCode(500).end("interrupted");
              }
            });

    // Create the HTTP server and attach the router
    vertx
        .createHttpServer()
        .requestHandler(router)
        .listen(8080)
        .onSuccess(
            server -> {
              log.info("HTTP server started on port 8080");
              startPromise.complete();
            })
        .onFailure(startPromise::fail);
  }

  public static void main(String[] args) {
    Vertx vertx = Vertx.vertx();
    vertx.deployVerticle(new MainVerticle());
    log.info("MainVerticle started");
  }
}
