package com.cm;

import quickfix.DefaultMessageFactory;
import quickfix.FileStoreFactory;
import quickfix.ScreenLogFactory;
import quickfix.SessionSettings;
import quickfix.SocketAcceptor;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class AppLauncher {
    public static void main(String[] args) {
        try {
            SessionSettings settings = new SessionSettings("order-service.cfg");
            OrderBroadcaster server = new OrderBroadcaster(8080);

            // 1. Create the shared queue
            BlockingQueue<Object> dbQueue = new LinkedBlockingQueue<>();

            // 2. Start the Consumer (Worker)
            OrderPersister persister = new OrderPersister(dbQueue);
            Thread persisterThread = new Thread(persister, "order-persister");
            persisterThread.start();

            // 3. Pass the Queue to the Producer (Application)
            OrderApplication application = new OrderApplication(server, dbQueue);

            FileStoreFactory storeFactory = new FileStoreFactory(settings);
            ScreenLogFactory logFactory = new ScreenLogFactory(settings);
            DefaultMessageFactory messageFactory = new DefaultMessageFactory();
            SocketAcceptor acceptor = new SocketAcceptor(application, storeFactory, settings,
                    logFactory, messageFactory);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    System.out.println("Shutdown signal received. Stopping services...");
                    persister.stop();
                    server.stop(1000);
                    acceptor.stop();
                } catch (Exception shutdownEx) {
                    shutdownEx.printStackTrace();
                }
            }, "graceful-shutdown"));

            acceptor.start();
            server.start();
            System.out.println("Order Service started. Listening on port 9876...");
            System.out.println(
                    "Resilience mode active: persistent sequence numbers and reconnect-safe FIX session settings enabled.");
            // Keep the process running
            System.in.read();
            persister.stop();
            server.stop(1000);
            acceptor.stop();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}