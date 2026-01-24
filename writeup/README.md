# CM Lab 2 - Writeup

Date: 24th January 2026

## 1. order-service.cfg

```cfg
[DEFAULT]
ConnectionType=acceptor
StartTime=00:00:00
EndTime=00:00:00
HeartBtInt=30
SenderCompID=EXEC_SERVER
TargetCompID=MINIFIX_CLIENT
UseDataDictionary=Y
DataDictionary=FIX44.xml
FileStorePath=./store

[SESSION]
BeginString=FIX.4.4
SocketAcceptPort=9876
```

I had to additionally add `FileStorePath` as the project was not running without it configured.

## 2. Screenshot of Java Output

![Java Output](./assets/java-output.png)

## 3. Changing SenderCompID Analysis

I changed the `SenderCompID` from `MINIFIX_CLIENT` to `MINIFIX_CLIENT2` for analysis. When I tried to connect again on MiniFIX, I get "Connection closed  by remote peer".

![SenderCompID Analysis](./assets/sendercompid-analysis.png)

## Additional: MiniFIX config

![QuickFIX config](./assets/quickfix-config.png)

![QuickFIX connect](./assets/quickfix-connect.png)

## Additional: Unit Test

I have written a Unit Test to verify connection with the Fix simulator.

Code can be viewed [here](../src/test/java/com/cm/OrderApplicationTest.java).

### Test Output

![Unit Test Output](./assets/unit-test-output.png)

## Additional: CI Pipeline

I have also written a .github workflow to run tests when code is pushed to the master branch. 

Workflow can be viewed [here](../.github/workflows/ci.yaml).

### CI Runner Output

![CI Runner Output](./assets/ci-runner-output.png)