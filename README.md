# Project Starter

This project is the solution to the Lotlinx Take‑Home Coding Challenge.

This project is the solution to the Lotlinx Take-Home Coding Challenge.
It demonstrates building a weather aggregation service using Vert.x in Java.

## Build and Run Project

```
interview-tech-challenge> mvn clean package

interview-tech-challenge-main> sh ./localBuildAndRun.sh

...
[main] INFO org.lotlinx.interview.MainVerticle - MainVerticle started
[vert.x-eventloop-thread-0] INFO org.lotlinx.interview.MainVerticle - HTTP server started on port 8080
```

# Test Endpoint

```
➜  Workspace curl http://localhost:8080/hello
Hello from Lotlinx!
```

## Test Endpoints

### Health
`http://localhost:8080/hello`

### Air pollution (original)
`http://localhost:8080/getCurrentAirPollution?latitude=43.653&longitude=-79.383`

### Weather (GET) — CSV
`http://localhost:8080/weather/current?cities=Winnipeg,Toronto,Paris`

### Weather (GET) — repeated params
`http://localhost:8080/weather/current?cities=Winnipeg&cities=Toronto`