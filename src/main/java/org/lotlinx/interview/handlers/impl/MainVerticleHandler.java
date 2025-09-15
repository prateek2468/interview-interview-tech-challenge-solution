package org.lotlinx.interview.handlers.impl;

import io.vertx.ext.web.RoutingContext;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainVerticleHandler {
  public static String getQueryParameter(String param, RoutingContext context) {
    String paramValue = context.request().getParam(param);
    if (paramValue != null && !paramValue.isEmpty()) {
      return paramValue;
    }
    return null;
  }

  public static boolean getQueryParameterBoolean(String param, RoutingContext context) {
    String paramValue = context.request().getParam(param);
    if (paramValue != null && !paramValue.isEmpty()) {
      return Boolean.parseBoolean(paramValue);
    }
    return false;
  }

  public static int getQueryParameterInteger(String param, RoutingContext context) {
    String paramValue = context.request().getParam(param);
    if (paramValue != null && !paramValue.isEmpty()) {
      return Integer.parseInt(paramValue);
    }
    return -1;
  }

  public static double getQueryParameterDouble(String param, RoutingContext context) {
    String paramValue = context.request().getParam(param);
    if (paramValue != null && !paramValue.isEmpty()) {
      return Double.parseDouble(paramValue);
    }
    return -1.00;
  }

  /** NEW: Parse CSV or repeated ?cities params into a normalized list. */
  public static List<String> getQueryParamMultiOrCSV(String name, RoutingContext ctx) {
    Set<String> out = new LinkedHashSet<>();

    var repeated = ctx.queryParam(name); // ?cities=A&cities=B
    if (repeated != null) {
      for (String s : repeated) {
        if (s == null) continue;
        for (String part : s.split(",")) {
          String t = part.trim();
          if (!t.isEmpty()) out.add(t);
        }
      }
    }

    String single = ctx.request().getParam(name); // ?cities=A,B
    if (single != null) {
      for (String part : single.split(",")) {
        String t = part.trim();
        if (!t.isEmpty()) out.add(t);
      }
    }
    return new ArrayList<>(out);
  }
}
