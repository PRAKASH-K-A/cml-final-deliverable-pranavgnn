package com.cm;

import quickfix.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class OrderApplicationTest {

    @Test
    void testAcceptorStartsAndAcceptsLogon() throws Exception {
        CountDownLatch acceptorLogon = new CountDownLatch(1);
        CountDownLatch initiatorLogon = new CountDownLatch(1);

        SessionSettings acceptorSettings = new SessionSettings("order-service.cfg");
        TestApplication acceptorApp = new TestApplication(acceptorLogon);
        SocketAcceptor acceptor = new SocketAcceptor(
                acceptorApp,
                new FileStoreFactory(acceptorSettings),
                acceptorSettings,
                new ScreenLogFactory(acceptorSettings),
                new DefaultMessageFactory());
        acceptor.start();

        try {
            Thread.sleep(500);

            SessionSettings initiatorSettings = createInitiatorSettings();
            TestApplication initiatorApp = new TestApplication(initiatorLogon);
            SocketInitiator initiator = new SocketInitiator(
                    initiatorApp,
                    new FileStoreFactory(initiatorSettings),
                    initiatorSettings,
                    new ScreenLogFactory(initiatorSettings),
                    new DefaultMessageFactory());
            initiator.start();

            try {
                assertTrue(acceptorLogon.await(10, TimeUnit.SECONDS),
                        "Acceptor should receive logon");
                assertTrue(initiatorLogon.await(10, TimeUnit.SECONDS),
                        "Initiator should complete logon");
            } finally {
                initiator.stop();
            }
        } finally {
            acceptor.stop();
        }
    }

    private SessionSettings createInitiatorSettings() {
        SessionSettings settings = new SessionSettings();
        SessionID sessionID = new SessionID("FIX.4.4", "MINIFIX_CLIENT", "EXEC_SERVER");

        settings.setString("ConnectionType", "initiator");
        settings.setString("StartTime", "00:00:00");
        settings.setString("EndTime", "00:00:00");
        settings.setString("HeartBtInt", "30");
        settings.setString("FileStorePath", "target/test-data/client");
        settings.setString("FileLogPath", "target/test-logs/client");
        settings.setString(sessionID, "SocketConnectHost", "localhost");
        settings.setString(sessionID, "SocketConnectPort", "9876");

        return settings;
    }

    static class TestApplication implements Application {
        private final CountDownLatch logonLatch;

        TestApplication(CountDownLatch logonLatch) {
            this.logonLatch = logonLatch;
        }

        @Override
        public void onLogon(SessionID sessionID) {
            logonLatch.countDown();
        }

        @Override
        public void onCreate(SessionID sessionID) {
        }

        @Override
        public void onLogout(SessionID sessionID) {
        }

        @Override
        public void toAdmin(Message message, SessionID sessionID) {
        }

        @Override
        public void fromAdmin(Message message, SessionID sessionID) {
        }

        @Override
        public void toApp(Message message, SessionID sessionID) {
        }

        @Override
        public void fromApp(Message message, SessionID sessionID) {
        }
    }
}