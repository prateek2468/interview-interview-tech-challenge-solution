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

  // Parse CSV or repeated cities params into list.
  public static List<String> getQueryParamMultiOrCSV(String name, RoutingContext context) {
    Set<String> out = new LinkedHashSet<>(); // Preserve the order of the input list

    // Takes care of both the case of "?cities= A & cities =B" and "cities = A , B "

    var repeated = context.queryParam(name); // cities=A&cities=B
    if (repeated != null) {
      for (String s : repeated) {
        if (s == null) continue;
        for (String part : s.split(",")) {
          String t = part.trim();
          if (!t.isEmpty()) out.add(t);
        }
      }
    }

    String single = context.request().getParam(name); // cities=A,B
    if (single != null) {
      for (String part : single.split(",")) {
        String t = part.trim();
        if (!t.isEmpty()) out.add(t);
      }
    }
    return new ArrayList<>(out);
  }
}
