package com.zzj.server.http.handler;

import com.alibaba.fastjson.JSON;
import com.zzj.common.utils.AESUtils;
import com.zzj.common.utils.EncoderUtils;
import com.zzj.common.utils.PropertyUtils;
import com.zzj.common.utils.SM4Utils;
import com.zzj.server.http.entity.HttpResponse;
import com.zzj.server.http.entity.RequestEntity;
import com.zzj.server.http.entity.ResponseEntity;
import com.zzj.server.proxy.session.ActiveSession;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.group.ChannelGroup;
import io.netty.handler.codec.http.*;
import io.netty.util.internal.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.bouncycastle.asn1.ocsp.Request;

import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.util.*;

@Slf4j
public class HttpServerHandler extends SimpleChannelInboundHandler<HttpObject> {

    private String token = PropertyUtils.getProperty("server.token");

    private static final String FAVICON_ICO = "/favicon.ico";

    private static final String URI_PREFIX = "/web";

    private static final String URI_LOGIN = "/web/login";

    private static final String URI_LIST_CLIENTS = "/web/clientList";

    private static final String URI_LIST_CHANNELS = "/web/channelList";

    private static final String URI_DISCONNECT = "/web/disconnect";


    @Override
    protected void channelRead0(ChannelHandlerContext ctx, HttpObject msg) throws Exception {
        String remoteAddress = getRemoteAddress(ctx.channel());
        log.info("remoteAddress {} start connect", remoteAddress);
        //http解码器会将http请求解析为两部分，request(请求行和请求体)和content(请求头)
        if (msg instanceof HttpRequest) {
            HttpRequest request = (HttpRequest) msg;
            HttpMethod method = request.method();
            String uri = request.uri();
            if (uri.equals(FAVICON_ICO)) {
                return;
            }
            HttpResponse<Object> objectHttpResponse = new HttpResponse<>();
            if (!uri.startsWith(URI_PREFIX)) {
                objectHttpResponse = HttpResponse.fail("404 not found");
            } else {
                //get从请求地址中获取入参
                if (method.equals(HttpMethod.GET)) {
                    //QueryStringDecoder queryStringDecoder = new QueryStringDecoder(uri, Charset.defaultCharset());
                    //log.info("GET请求入参 {}", queryStringDecoder.parameters());
                } else if (method.equals(HttpMethod.POST)) {
                    FullHttpRequest fullRequest = (FullHttpRequest) msg;
                    //根据不同content_type处理入参
                    objectHttpResponse = dealFullHttpRequest(fullRequest);
                }
            }
            byte[] resBytes = JSON.toJSONBytes(objectHttpResponse);
            //http具体返回信息
            FullHttpResponse response = new DefaultFullHttpResponse(((HttpRequest) msg).protocolVersion(), HttpResponseStatus.OK,
                    Unpooled.wrappedBuffer(resBytes));
            response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain;charset=UTF-8");
            response.headers().set(HttpHeaderNames.CONTENT_LENGTH, response.content().readableBytes());

            boolean keepAlive = HttpUtil.isKeepAlive(request);
            if (keepAlive) {
                response.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
                ctx.writeAndFlush(response);
            } else {
                ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
            }
        } else if (msg instanceof HttpContent) {
            log.info("HttpContent ==> {}", msg);
        }
    }

    /**
     * 根据不同请求头处理post请求
     *
     * @param fullRequest
     */
    private HttpResponse dealFullHttpRequest(FullHttpRequest fullRequest) throws Exception {
        String contentType = fullRequest.headers().get(HttpHeaderNames.CONTENT_TYPE);
        String contentLength = fullRequest.headers().get(HttpHeaderNames.CONTENT_LENGTH);
        if (StringUtil.isNullOrEmpty(contentType)) {
            return HttpResponse.fail("解析请求头异常");
        }
        ByteBuf requestContent = fullRequest.content();
        if (HttpHeaderValues.APPLICATION_JSON.toString().equals(contentType)) {
            String requestStr = requestContent.toString(Charset.defaultCharset());
            RequestEntity requestEntity = JSON.parseObject(requestStr, RequestEntity.class);
            try {
                String requestTimeStamp = requestEntity.getRequestTimeStamp();
                if (Long.valueOf(requestTimeStamp) < System.currentTimeMillis() - 10000) {
                    return HttpResponse.fail("参数解析异常");
                }
            } catch (Exception e) {
                e.printStackTrace();
                return HttpResponse.fail("参数解析异常");
            }
            String uri = fullRequest.uri();
            if (URI_LOGIN.equals(uri)) {
                return dealLogin(requestEntity);
            } else if (URI_LIST_CLIENTS.equals(uri)) {
                return dealListClients(requestEntity);
            } else if (URI_LIST_CHANNELS.equals(uri)) {
                return dealListChannels(requestEntity);
            } else if (URI_DISCONNECT.equals(uri)) {
                return dealDisconnect(requestEntity);
            }
        } else if (HttpHeaderValues.APPLICATION_X_WWW_FORM_URLENCODED.toString().equals(contentType)) { //表单
            String requestStr = requestContent.toString(Charset.defaultCharset());
            QueryStringDecoder queryStringDecoder = new QueryStringDecoder(requestStr, Charset.defaultCharset(), false);
            Map<String, List<String>> parameters = queryStringDecoder.parameters();
            log.info("请求参数 {}", parameters);
        } else if (HttpHeaderValues.MULTIPART_FORM_DATA.toString().equals(contentType) ||
                contentType.contains(HttpHeaderValues.MULTIPART_FORM_DATA)) { //可携带文件的表单
            log.info("请求参数 {}", requestContent);
        } else if (HttpHeaderValues.BINARY.toString().equals(contentType)) {

        }
        return HttpResponse.fail("未知异常");
    }

    private HttpResponse dealDisconnect(RequestEntity decoded) {
        String clientChannelId = decoded.getClientChannelId();
        ActiveSession.removeInActiveChannels(clientChannelId);
        return HttpResponse.ok();
    }

    private HttpResponse dealListChannels(RequestEntity decoded) {
        String clientChannelId = decoded.getClientChannelId();
        List<ResponseEntity> list = new ArrayList<>();
        ChannelGroup proxyClients = ActiveSession.getProxyClients(clientChannelId);
        if (proxyClients != null && !proxyClients.isEmpty()) {
            Iterator<Channel> iterator = proxyClients.iterator();
            while (iterator.hasNext()) {
                Channel next = iterator.next();
                String channelId = next.id().asLongText();
                if (channelId.equals(clientChannelId)) {
                    continue;
                }
                ResponseEntity res = new ResponseEntity();
                res.setProxyChannelId(next.id().asLongText());
                InetSocketAddress address = (InetSocketAddress) next.localAddress();
                res.setProxyPort(address.getPort());
                res.setClientChannelId(clientChannelId);
                list.add(res);
            }
        }
        return HttpResponse.ok(list);
    }

    private HttpResponse dealListClients(RequestEntity decoded) {
        List<ResponseEntity> list = new ArrayList<>();
        ChannelGroup proxyChannels = ActiveSession.getProxyChannels();
        if (!proxyChannels.isEmpty()) {
            Iterator<Channel> iterator = proxyChannels.iterator();
            while (iterator.hasNext()) {
                Channel next = iterator.next();
                ResponseEntity res = new ResponseEntity();
                String clientId = next.id().asLongText();
                res.setClientChannelId(clientId);
                String remoteAddress = getRemoteAddress(next);
                res.setClientAddress(remoteAddress);
                ChannelGroup proxyClients = ActiveSession.getProxyClients(clientId);
                res.setActiveChannelCount(proxyClients == null ? 0 : proxyClients.size() - 1);
                list.add(res);
            }
        }
        return HttpResponse.ok(list);
    }

    private String getRemoteAddress(Channel next) {
        InetSocketAddress address = (InetSocketAddress) next.remoteAddress();
        StringBuilder stringBuilder = new StringBuilder();
        return stringBuilder.append(address.getHostString()).append(":").append(address.getPort()).toString();
    }

    private HttpResponse dealLogin(RequestEntity decoded) {
        if (token.equals(decoded.getToken())) {
            return HttpResponse.ok();
        } else {
            return HttpResponse.fail("认证错误");
        }
    }
}
