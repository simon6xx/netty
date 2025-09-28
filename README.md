## 概述

1. **Netty** 是高性能的网络框架，负责连接与 IO
2. **WebSocket** 是浏览器/客户端可用的长连接协议，负责语义（握手、帧、控制等）
3. 两者结合能让你用 Netty 的性能去承载浏览器可直接使用的双向实时通信（即聊天室、实时推送等）。单独用 Netty 可以实现任何协议，但若客户端是浏览器或需要 Web 标准，就必须用 WebSocket（或把 Netty 实现 WebSocket）

## 整体流程

1. 浏览器访问 `http://localhost:8080/`，Spring Boot 的静态资源（`index.html`）返回页面
2. 页面里的 JS 创建 `new WebSocket("ws://localhost:8081/ws")`，这是一个 **HTTP 升级（Upgrade）请求**：浏览器发一个带 `Upgrade: websocket` 的 HTTP GET 请求到 `/ws`
3. Netty 在 8081 端口的 pipeline（HttpServerCodec → HttpObjectAggregator → WebSocketServerProtocolHandler → TextWebSocketFrameHandler）接收请求：
    - `HttpServerCodec` 将 TCP 字节流解码成 HTTP 请求对象
    - `WebSocketServerProtocolHandler` 识别到 Upgrade 请求并完成握手（返回 `101 Switching Protocols`），把连接从 HTTP 模式切换到 WebSocket 模式
    - 握手完成后，后续的数据以 **WebSocket 帧**（Text/Binary/Ping/Pong/Close）形式在 pipeline 中流动，`TextWebSocketFrameHandler` 处理文本帧
4. `TextWebSocketFrameHandler` 的 `handlerAdded` 会把 Channel 加入到一个全局 `ChannelGroup`（线程安全），用来广播。收到消息时 `channelRead0` 把消息用 `group.writeAndFlush(...)` 广播给所有连接（实现聊天室）
5. 客户端收到 WebSocket 消息后在页面上展示。断线/重连、心跳由前端或 Netty 的 `IdleStateHandler`（可选）配合实现

## 关键代码点

1. **@Component + @PostConstruct 启动 Netty**：在 Spring 管理的 Bean 生命周期里启动/关闭 Netty（`@PreDestroy` 关闭）。好处是 Netty 与 Spring 的生命周期一致，便于配置/注入/日志统一管理
2. **ServerBootstrap + NioEventLoopGroup(boss/worker)**：boss 负责 accept，worker 负责读写 IO。这样实现高并发、非阻塞的网络模型（避免每个连接都占一个线程）
3. **HttpServerCodec + HttpObjectAggregator**：因为 WebSocket 握手最初是 HTTP 请求，需要 HTTP 编解码并把分片聚合成完整的 `FullHttpRequest`
4. **WebSocketServerProtocolHandler("/ws")**：绝大多数繁琐的工作都交给它：校验请求头、计算 `Sec-WebSocket-Accept`、处理 ping/pong、close、帧分片等。这样你不用自己手写握手与帧解析
5. **TextWebSocketFrameHandler**：接收 `TextWebSocketFrame`，实现应用逻辑（广播、用户管理、消息格式化）
6. **ChannelGroup**：Netty 提供的线程安全集合，方便广播，且性能很好（避免自己维护线程安全集合）