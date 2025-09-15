package org.lotlinx.interview.util;

import static org.lotlinx.interview.Constants.GLOBAL_SLEEP_TIME;

import io.vertx.core.*;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.http.HttpMethod;
import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.web.client.HttpRequest;
import io.vertx.ext.web.client.WebClient;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientHelper {
  private static final Logger LOGGER = LoggerFactory.getLogger(WebClientHelper.class);

  public static void sendHttpRequest(
      HttpMethod method,
      String hostname,
      String uri,
      JsonObject requestBody,
      MultiMap headers,
      MultiMap queryParams,
      Vertx vertx,
      Handler<AsyncResult<JsonObject>> handler)
      throws InterruptedException {
    Promise<JsonObject> result = Promise.promise();
    result.future().onComplete(handler);
    Thread.sleep(GLOBAL_SLEEP_TIME);

    LOGGER.debug("calling " + hostname + uri + " with " + requestBody.toString());
    WebClient client = WebClient.create(vertx);

    HttpRequest<Buffer> httpRequest = null;

    if (method == HttpMethod.POST) {
      httpRequest = client.post(443, hostname, uri);
    } else {
      httpRequest = client.get(443, hostname, uri);
    }
    httpRequest = httpRequest.ssl(true);

    if (headers != null || !headers.isEmpty()) {
      httpRequest = httpRequest.putHeaders(headers);
    }

    if (queryParams != null || !queryParams.isEmpty()) {
      for (Map.Entry<String, String> query : queryParams.entries()) {
        httpRequest = httpRequest.setQueryParam(query.getKey(), query.getValue());
      }
    }

    if (!requestBody.isEmpty()) {
      httpRequest = httpRequest.putHeader("Content-Type", "application/json");
      httpRequest.sendJsonObject(
          new JsonObject(requestBody.toString()),
          ar -> {
            if (ar.succeeded()) {
              try {
                JsonObject response = ar.result().bodyAsJsonObject();
                LOGGER.warn("sendHttpRequest: Request successful");
                result.complete(response);
              } catch (Exception e) {
                String failedBody = ar.result().bodyAsString();
                LOGGER.warn(
                    "sendHttpRequest: Request successful but body failed to parse: " + failedBody);
                result.fail(e);
              }
            } else {
              LOGGER.warn("sendHttpRequest: Request failed");
              result.fail(ar.cause());
            }
          });
    } else {
      httpRequest.send(
          ar -> {
            if (ar.succeeded()) {
              try {
                String response = ar.result().bodyAsString();

                try {
                  JsonObject obj = new JsonObject(response);
                  result.complete(obj);
                } catch (DecodeException ex) {
                  result.complete(new JsonObject().put("message", response));
                }
                LOGGER.warn("sendHttpRequest: Request successful");
              } catch (Exception e) {
                String failedBody = ar.result().bodyAsString();
                LOGGER.warn(
                    "sendHttpRequest: Request successful but body failed to parse: " + failedBody);
                result.fail(e);
              }
            } else {
              LOGGER.warn("sendHttpRequest: Request failed");
              result.fail(ar.cause());
            }
          });
    }
  }
}
