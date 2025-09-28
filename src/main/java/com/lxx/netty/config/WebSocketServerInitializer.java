package com.lxx.netty.config;

import com.lxx.netty.handler.TextWebSocketFrameHandler;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.group.ChannelGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.stream.ChunkedWriteHandler;
import io.netty.handler.timeout.IdleStateHandler;

public class WebSocketServerInitializer extends ChannelInitializer<SocketChannel> {

    private final ChannelGroup group;

    public WebSocketServerInitializer(ChannelGroup group) {
        this.group = group;
    }

    @Override
    protected void initChannel(SocketChannel socketChannel) {
        ChannelPipeline pipeline = socketChannel.pipeline();
        // HTTP 编解码
        pipeline.addLast(new HttpServerCodec());
        pipeline.addLast(new HttpObjectAggregator(65536));
        pipeline.addLast(new ChunkedWriteHandler());
        // 心跳检测
        pipeline.addLast(new IdleStateHandler(60, 0, 0));
        // WebSocket 协议处理器，路径为 /ws ，会处理握手和 ping/pong
        pipeline.addLast(new WebSocketServerProtocolHandler("/ws"));
        // 文本帧处理器（广播）
        pipeline.addLast(new TextWebSocketFrameHandler(group));
    }
}
