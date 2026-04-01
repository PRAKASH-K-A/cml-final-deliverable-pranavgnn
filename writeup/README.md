# CM Lab 10 - Writeup

Date: 1st April 2026

## Resilience Log

```
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.SocketAcceptor - SessionTimer started
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketAcceptor - Listening for connections at 0.0.0.0/0.0.0.0:9876 for session(s) [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT]
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Started QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketInitiator - SessionTimer started
[QFJ Message Processor] INFO quickfix.SocketInitiator - Started QFJ Message Processor
[NioProcessor-2] INFO quickfix.mina.acceptor.AcceptorIoHandler - MINA session created: local=/127.0.0.1:9876, class org.apache.mina.transport.socket.nio.NioSocketSession, remote=/127.0.0.1:52141
[main] INFO quickfix.SocketInitiator - Logging out all sessions
[main] INFO quickfix.SocketInitiator - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketInitiator - Stopped QFJ Message Processor
[main] INFO quickfix.SocketAcceptor - Logging out all sessions
[main] INFO quickfix.SocketAcceptor - No longer accepting connections on /[0:0:0:0:0:0:0:0]:9876
[main] INFO quickfix.SocketAcceptor - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Stopped QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.SocketAcceptor - SessionTimer started
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false      
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketAcceptor - Listening for connections at 0.0.0.0/0.0.0.0:9876 for session(s) [FIX.4.4:EXEC_SERVER->MINIFIX_CLIENT]
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Started QFJ Message Processor
[main] INFO quickfix.DefaultSessionSchedule - [FIX.4.4:MINIFIX_CLIENT->EXEC_SERVER] daily, 00:00:00-UTC - 00:00:00-UTC
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketTcpNoDelay=true
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWrites=false      
[main] INFO quickfix.mina.NetworkingOptions - Socket option: SocketSynchronousWriteTimeout=30000
[main] INFO quickfix.SocketInitiator - SessionTimer started
[QFJ Message Processor] INFO quickfix.SocketInitiator - Started QFJ Message Processor
[NioProcessor-30] INFO quickfix.mina.acceptor.AcceptorIoHandler - MINA session created: local=/127.0.0.1:9876, class org.apache.mina.transport.socket.nio.NioSocketSession, remote=/127.0.0.1:49471
[main] INFO quickfix.SocketInitiator - Logging out all sessions
[main] INFO quickfix.SocketInitiator - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketInitiator - Stopped QFJ Message Processor
[main] INFO quickfix.SocketAcceptor - Logging out all sessions
[main] INFO quickfix.SocketAcceptor - No longer accepting connections on /[0:0:0:0:0:0:0:0]:9876
[main] INFO quickfix.SocketAcceptor - SessionTimer canceled
[QFJ Message Processor] INFO quickfix.SocketAcceptor - Stopped QFJ Message Processor
```