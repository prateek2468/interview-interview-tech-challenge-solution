package org.lotlinx.interview;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.vertx.core.Vertx;
import io.vertx.ext.web.client.WebClient;
import io.vertx.junit5.VertxExtension;
import io.vertx.junit5.VertxTestContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@ExtendWith(VertxExtension.class)
public class HelloTest {

  private static Logger log = LoggerFactory.getLogger(HelloTest.class);

  @BeforeEach
  void deploy_verticle(Vertx vertx, VertxTestContext testContext) {
    log.info("Deploying verticle");
    vertx.deployVerticle(
        new MainVerticle(), testContext.succeeding(id -> testContext.completeNow()));
  }

  @Test
  void get_hello_endpoint(Vertx vertx, VertxTestContext testContext) {
    WebClient client = WebClient.create(vertx);

    client
        .getAbs("http://localhost:8080/hello")
        .send()
        .onSuccess(
            response -> {
              testContext.verify(
                  () -> {
                    assertEquals(200, response.statusCode());
                    assertEquals("Hello from Lotlinx!", response.bodyAsString());
                    testContext.completeNow();
                  });
            })
        .onFailure(testContext::failNow);
  }
}
