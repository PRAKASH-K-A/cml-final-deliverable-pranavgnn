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
            new Thread(persister).start();

            // 3. Pass the Queue to the Producer (Application)
            OrderApplication application = new OrderApplication(server, dbQueue);

            FileStoreFactory storeFactory = new FileStoreFactory(settings);
            ScreenLogFactory logFactory = new ScreenLogFactory(settings);
            DefaultMessageFactory messageFactory = new DefaultMessageFactory();
            SocketAcceptor acceptor = new SocketAcceptor(application, storeFactory, settings,
                    logFactory, messageFactory);
            acceptor.start();
            server.start();
            System.out.println("Order Service started. Listening on port 9876...");
            // Keep the process running
            System.in.read();
            acceptor.stop();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}