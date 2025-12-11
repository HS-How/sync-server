package com.npc.sync.server;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpRequestDecoder;
import io.netty.handler.codec.http.HttpResponseEncoder;

@Component
public class ServerChannelInitializer extends ChannelInitializer<SocketChannel> {

    @Autowired
    ServerChannelHandler serverChannelHandler;

    @Override
    protected void initChannel(SocketChannel ch) throws Exception {
        // 编码解码
        ch.pipeline().addLast("decoder", new HttpRequestDecoder())
            .addLast("encoder",new HttpResponseEncoder())
            .addLast("aggregator",new HttpObjectAggregator(100*1024*1024)) // 100MB max
            .addLast("handler",serverChannelHandler);
    }

    
}
