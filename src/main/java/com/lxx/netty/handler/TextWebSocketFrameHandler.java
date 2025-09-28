package com.lxx.netty.handler;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.group.ChannelGroup;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;

public class TextWebSocketFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private final ChannelGroup group;

    public TextWebSocketFrameHandler(ChannelGroup group) {
        this.group = group;
    }

    @Override
    public void handlerAdded(ChannelHandlerContext ctx) {
        Channel incoming = ctx.channel();
        group.add(incoming);
        String joinMsg = "[SYSTEM] - " + incoming.remoteAddress() + " joined";
        group.writeAndFlush(new TextWebSocketFrame(joinMsg));
    }

    @Override
    public void handlerRemoved(ChannelHandlerContext ctx) {
        Channel incoming = ctx.channel();
        String leftMsg = "[SYSTEM] - " + incoming.remoteAddress() + " left";
        group.writeAndFlush(new TextWebSocketFrame(leftMsg));
        // Channel 会自动从 group 移除
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame msg) {
        Channel incoming = ctx.channel();
        String text = msg.text();
        // 广播给所有人（包括发送者）
        group.writeAndFlush(new TextWebSocketFrame("[" + incoming.remoteAddress() + "] " + text));
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        cause.printStackTrace();
        ctx.close();
    }
}
