package com.npc.sync.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class NettyServer {
    private static final Logger log = LoggerFactory.getLogger(NettyServer.class);
    
    // Boss事件轮询线程组
    private EventLoopGroup boss = new NioEventLoopGroup(1);
    // Worker事件轮询线程组
    private EventLoopGroup worker = new NioEventLoopGroup();

    private Channel channel;

    @Autowired
    ServerChannelInitializer serverChannelInitializer;

    @Value("${netty.port}")
    private Integer port;

    @PostConstruct
    public ChannelFuture start() {
        ServerBootstrap serverBootstrap = new ServerBootstrap();
        serverBootstrap.group(boss, worker)
            //表示系统用于临时存放已完成三次握手的请求的队列的最大长度,如果连接建立频繁，服务器处理创建新连接较慢，可以适当调大这个参数
            .option(ChannelOption.SO_BACKLOG, 128)
            .channel(NioServerSocketChannel.class)
            .childHandler(serverChannelInitializer);

        // 绑定端口并接受连接
        ChannelFuture channelFuture = serverBootstrap.bind(port).syncUninterruptibly();
        
        // 获取Channel
        channel = channelFuture.channel();
        
        if(channelFuture.isSuccess() && channelFuture!=null) {
            log.info("Netty server 服务启动成功, 端口port = {}", port);
        }else{
            log.info("Netty server 服务启动失败");
        }

        return channelFuture;
    }

    @PreDestroy
    public void destroy(){
        if(channel != null){
            channel.close();
        }

        worker.shutdownGracefully();
        boss.shutdownGracefully();
        log.info("Netty server 服务关闭成功");
    }
}
