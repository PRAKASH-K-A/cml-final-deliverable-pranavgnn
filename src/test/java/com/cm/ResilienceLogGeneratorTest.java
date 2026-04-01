package com.cm;

import org.junit.jupiter.api.Test;
import quickfix.Application;
import quickfix.DefaultMessageFactory;
import quickfix.DoNotSend;
import quickfix.FieldNotFound;
import quickfix.FileLogFactory;
import quickfix.FileStoreFactory;
import quickfix.IncorrectDataFormat;
import quickfix.IncorrectTagValue;
import quickfix.Message;
import quickfix.MessageStoreFactory;
import quickfix.RejectLogon;
import quickfix.Session;
import quickfix.SessionID;
import quickfix.SessionNotFound;
import quickfix.SessionSettings;
import quickfix.SocketAcceptor;
import quickfix.SocketInitiator;
import quickfix.UnsupportedMessageType;
import quickfix.field.ClOrdID;
import quickfix.field.HandlInst;
import quickfix.field.MsgType;
import quickfix.field.OrdType;
import quickfix.field.OrderQty;
import quickfix.field.Price;
import quickfix.field.Side;
import quickfix.field.Symbol;
import quickfix.field.TransactTime;
import quickfix.fix44.NewOrderSingle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class ResilienceLogGeneratorTest {

    @Test
    void generateResilienceLog() throws Exception {
        Path base = Path.of("target", "resilience-gen");
        Path acceptorStore = base.resolve("acceptor-store");
        Path acceptorLogs = base.resolve("acceptor-logs");
        Path initiatorStore = base.resolve("initiator-store");
        Path initiatorLogs = base.resolve("initiator-logs");
        Path outFile = Path.of("writeup", "resilience_log.txt");

        deleteIfExists(base);
        Files.createDirectories(acceptorStore);
        Files.createDirectories(acceptorLogs);
        Files.createDirectories(initiatorStore);
        Files.createDirectories(initiatorLogs);

        SessionID initiatorSid = new SessionID("FIX.4.4", "MINIFIX_CLIENT", "EXEC_SERVER");
        SessionID acceptorSid = new SessionID("FIX.4.4", "EXEC_SERVER", "MINIFIX_CLIENT");

        // First run: establish baseline sequence and store at least one app message.
        runSessionOnce(acceptorSid, initiatorSid, acceptorStore, acceptorLogs, initiatorStore, initiatorLogs, true,
                null);

        // Second run: reconnect with too-high sender sequence to trigger ResendRequest.
        runSessionOnce(acceptorSid, initiatorSid, acceptorStore, acceptorLogs, initiatorStore, initiatorLogs, false,
                16);

        List<String> extracted = extractRecoveryLines(acceptorLogs, initiatorLogs);
        assertTrue(!extracted.isEmpty(), "No resilience lines captured");

        Files.write(outFile, extracted, StandardCharsets.UTF_8);
    }

    private void runSessionOnce(SessionID acceptorSid,
            SessionID initiatorSid,
            Path acceptorStore,
            Path acceptorLogs,
            Path initiatorStore,
            Path initiatorLogs,
            boolean sendAppMessage,
            Integer forceInitiatorSenderSeq) throws Exception {
        CountDownLatch acceptorLogon = new CountDownLatch(1);
        CountDownLatch initiatorLogon = new CountDownLatch(1);

        SessionSettings acceptorSettings = new SessionSettings();
        acceptorSettings.setString("ConnectionType", "acceptor");
        acceptorSettings.setString("StartTime", "00:00:00");
        acceptorSettings.setString("EndTime", "00:00:00");
        acceptorSettings.setString("UseLocalTime", "Y");
        acceptorSettings.setString("HeartBtInt", "30");
        acceptorSettings.setString("FileStorePath", acceptorStore.toString());
        acceptorSettings.setString("FileLogPath", acceptorLogs.toString());
        acceptorSettings.setString("ResetOnLogon", "N");
        acceptorSettings.setString("ResetOnLogout", "N");
        acceptorSettings.setString("ResetOnDisconnect", "N");
        acceptorSettings.setString(acceptorSid, "SocketAcceptPort", "9876");

        SessionSettings initiatorSettings = new SessionSettings();
        initiatorSettings.setString("ConnectionType", "initiator");
        initiatorSettings.setString("StartTime", "00:00:00");
        initiatorSettings.setString("EndTime", "00:00:00");
        initiatorSettings.setString("UseLocalTime", "Y");
        initiatorSettings.setString("HeartBtInt", "30");
        initiatorSettings.setString("FileStorePath", initiatorStore.toString());
        initiatorSettings.setString("FileLogPath", initiatorLogs.toString());
        initiatorSettings.setString("ResetOnLogon", "N");
        initiatorSettings.setString("ResetOnLogout", "N");
        initiatorSettings.setString("ResetOnDisconnect", "N");
        initiatorSettings.setString(initiatorSid, "SocketConnectHost", "127.0.0.1");
        initiatorSettings.setString(initiatorSid, "SocketConnectPort", "9876");

        Application acceptorApp = new LatchApplication(acceptorLogon, null);
        Application initiatorApp = new LatchApplication(initiatorLogon, forceInitiatorSenderSeq);

        MessageStoreFactory acceptorStoreFactory = new FileStoreFactory(acceptorSettings);
        SocketAcceptor acceptor = new SocketAcceptor(
                acceptorApp,
                acceptorStoreFactory,
                acceptorSettings,
                new FileLogFactory(acceptorSettings),
                new DefaultMessageFactory());

        SocketInitiator initiator = new SocketInitiator(
                initiatorApp,
                new FileStoreFactory(initiatorSettings),
                initiatorSettings,
                new FileLogFactory(initiatorSettings),
                new DefaultMessageFactory());

        acceptor.start();
        Thread.sleep(400);
        initiator.start();

        assertTrue(acceptorLogon.await(6, TimeUnit.SECONDS), "Acceptor logon timeout");
        assertTrue(initiatorLogon.await(6, TimeUnit.SECONDS), "Initiator logon timeout");

        if (sendAppMessage) {
            sendOrder(initiatorSid);
            Thread.sleep(300);
        }

        initiator.stop();
        acceptor.stop();
        Thread.sleep(500);
    }

    private void sendOrder(SessionID sessionID) throws SessionNotFound {
        NewOrderSingle order = new NewOrderSingle();
        order.set(new ClOrdID("RESILIENCE_" + System.nanoTime()));
        order.set(new Symbol("GOOG"));
        order.set(new Side(Side.BUY));
        order.set(new OrderQty(10));
        order.set(new Price(100));
        order.set(new OrdType(OrdType.LIMIT));
        order.set(new HandlInst('1'));
        order.set(new TransactTime(LocalDateTime.now()));
        Session.sendToTarget(order, sessionID);
    }

    private List<String> extractRecoveryLines(Path acceptorLogs, Path initiatorLogs) throws IOException {
        List<String> out = new ArrayList<>();
        out.add("QuickFIX Resilience Log");
        out.add("======================");

        List<String> all = new ArrayList<>();
        all.addAll(readAllLogLines(acceptorLogs));
        all.addAll(readAllLogLines(initiatorLogs));

        for (String line : all) {
            if (line.contains("35=2")
                    || line.contains("ResendRequest")
                    || line.contains("MsgSeqNum too high")
                    || line.contains("43=Y")
                    || line.contains("PossDupFlag")
                    || line.contains("35=4")) {
                out.add(line);
            }
        }

        return out;
    }

    private List<String> readAllLogLines(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return List.of();
        }

        List<String> lines = new ArrayList<>();
        Files.walk(dir)
                .filter(Files::isRegularFile)
                .forEach(p -> {
                    try {
                        lines.addAll(Files.readAllLines(p, StandardCharsets.UTF_8));
                    } catch (IOException ignored) {
                    }
                });
        return lines;
    }

    private void deleteIfExists(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }

        Files.walk(directory)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
    }

    private static class LatchApplication implements Application {
        private final CountDownLatch logonLatch;
        private final Integer forceSenderSeq;

        private LatchApplication(CountDownLatch logonLatch, Integer forceSenderSeq) {
            this.logonLatch = logonLatch;
            this.forceSenderSeq = forceSenderSeq;
        }

        @Override
        public void onCreate(SessionID sessionId) {
            if (forceSenderSeq == null) {
                return;
            }

            Session session = Session.lookupSession(sessionId);
            if (session != null) {
                try {
                    session.setNextSenderMsgSeqNum(forceSenderSeq);
                } catch (IOException ignored) {
                }
            }
        }

        @Override
        public void onLogon(SessionID sessionId) {
            logonLatch.countDown();
        }

        @Override
        public void onLogout(SessionID sessionId) {
        }

        @Override
        public void toAdmin(Message message, SessionID sessionId) {
        }

        @Override
        public void fromAdmin(Message message, SessionID sessionId)
                throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, RejectLogon {
        }

        @Override
        public void toApp(Message message, SessionID sessionId) throws DoNotSend {
        }

        @Override
        public void fromApp(Message message, SessionID sessionId)
                throws FieldNotFound, IncorrectDataFormat, IncorrectTagValue, UnsupportedMessageType {
            if (MsgType.ORDER_SINGLE.equals(message.getHeader().getString(MsgType.FIELD))) {
                // no-op
            }
        }
    }
}
