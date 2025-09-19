package com.zzj.client.window;

import com.alibaba.fastjson.JSON;
import com.zzj.client.system.handler.ProxyClientHandler;
import com.zzj.client.system.proxy.TcpClient;
import com.zzj.client.system.session.ActiveSession;
import com.zzj.client.utils.ThreadPoolUtils;
import com.zzj.common.codec.ProxyFrameDecoder;
import com.zzj.common.codec.ProxyMessageCodec;
import com.zzj.common.contants.ProxyContants;
import com.zzj.common.entity.ProxyMessage;
import com.zzj.common.utils.PropertyUtils;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.internal.StringUtil;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

@Slf4j
public class WindowController implements Initializable {

    TcpClient proxyClient = TcpClient.getInstance();

    private static final String CONFIG_PATH = "./clientProxyConfig.json";

    @FXML
    private Button addProxy;

    @FXML
    private Button saveConfig;

    @FXML
    private Button connectProxy1;

    @FXML
    private Button connectProxy2;

    @FXML
    private Button connectProxy3;

    @FXML
    private Button connectServer;

    @FXML
    private Circle connectStatus1;

    @FXML
    private Circle connectStatus2;

    @FXML
    private Circle connectStatus3;

    @FXML
    private ChoiceBox<String> decodeType;

    @FXML
    private Button disConnectServer;

    @FXML
    private Button disconnectProxy1;

    @FXML
    private Button disconnectProxy2;

    @FXML
    private Button disconnectProxy3;

    @FXML
    private TextField localPort1;

    @FXML
    private TextField localPort2;

    @FXML
    private TextField localPort3;

    @FXML
    private Label notice;

    @FXML
    private Pane proxyItem;

    @FXML
    private Pane proxyItem1;

    @FXML
    private Pane proxyItem2;

    @FXML
    private Pane proxyList;

    @FXML
    private TextField remotePort1;

    @FXML
    private TextField remotePort2;

    @FXML
    private TextField remotePort3;

    @FXML
    private TextField serverAddress;

    @FXML
    private TextField serverPort;

    @FXML
    private TextField serverToken;

    static Thread listenThread;


    @FXML
    void addProxyClick(MouseEvent event) {

    }

    @FXML
    void saveConfigClick(MouseEvent event) throws IOException {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        ConnectionInfo connectionInfo = new ConnectionInfo();
        connectionInfo.setServerAddress(serverAddress.getText());
        connectionInfo.setServerPort(serverPort.getText());
        connectionInfo.setServerToken(serverToken.getText());
        connectionInfo.setDecodeType(decodeType.getValue());
        connectionInfo.setLocalPort1(localPort1.getText());
        connectionInfo.setRemotePort1(remotePort1.getText());
        connectionInfo.setLocalPort2(localPort2.getText());
        connectionInfo.setRemotePort2(remotePort2.getText());
        connectionInfo.setLocalPort3(localPort3.getText());
        connectionInfo.setRemotePort3(remotePort3.getText());
        String configJson = JSON.toJSONString(connectionInfo);
        try (RandomAccessFile raf = new RandomAccessFile(CONFIG_PATH, "rw")) {
            raf.write(configJson.getBytes(StandardCharsets.UTF_8));
            noticeAlert("配置保存成功", Alert.AlertType.INFORMATION);
        } catch (Exception e) {
            noticeAlert("保存失败,error "+e.getMessage(),Alert.AlertType.WARNING);
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        setMaxLength(serverAddress, 30);
        setMaxLength(serverPort, 5);
        setMaxLength(serverToken, 30);

        setMaxLength(remotePort1, 5);
        setMaxLength(localPort1, 5);
        setMaxLength(remotePort2, 5);
        setMaxLength(localPort2, 5);
        setMaxLength(remotePort3, 5);
        setMaxLength(localPort3, 5);

        connectServer.setDisable(ActiveSession.serverChannelActive());
        disConnectServer.setDisable(!ActiveSession.serverChannelActive());
        if (ActiveSession.serverChannelActive()) {
            notice.setText("已连接");
            notice.setTextFill(Color.GREEN);
            flipConnectInfo(true);
        } else {
            notice.setText("未连接");
            notice.setTextFill(Color.web("#787878"));
            flipConnectInfo(false);
        }

        try (RandomAccessFile raf = new RandomAccessFile(CONFIG_PATH, "r")) {
            byte[] bytes = new byte[8096];
            raf.read(bytes);
            String configJson = new String(bytes);
            ConnectionInfo config = JSON.parseObject(configJson, ConnectionInfo.class);
            serverAddress.setText(config.getServerAddress());
            serverPort.setText(config.getServerPort());
            serverToken.setText(config.getServerToken());
            decodeType.setValue(config.getDecodeType());
            localPort1.setText(config.getLocalPort1());
            remotePort1.setText(config.getRemotePort1());
            localPort2.setText(config.getLocalPort2());
            remotePort2.setText(config.getRemotePort2());
            localPort3.setText(config.getLocalPort3());
            remotePort3.setText(config.getRemotePort3());
        } catch (Exception e) {
            log.warn("config file not exists");
        }
    }

    private void setMaxLength(TextField textField, int maxLength) {
        TextFormatter<String> formatter = new TextFormatter<>(change -> {
            if (change.getControlNewText().length() > maxLength) {
                return null;
            }
            return change;
        });
        textField.setTextFormatter(formatter);
    }

    @FXML
    void connectServerClick(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        String serverAddressText = serverAddress.getText();
        String serverPortText = serverPort.getText();
        if (StringUtil.isNullOrEmpty(serverAddressText) || StringUtil.isNullOrEmpty(serverPortText)) {
            noticeAlert("请输入服务器地址和端口",Alert.AlertType.WARNING);
            return;
        }
        if (!WindowContants.ADDRESS.matcher(serverAddressText).matches() &&
                !WindowContants.IPV4.matcher(serverAddressText).matches() &&
                !PropertyUtils.getProperty("proxy.target.address").equals(serverAddressText)) {
            noticeAlert("请输入正确的服务器地址",Alert.AlertType.WARNING);
            return;
        }
        if (!WindowContants.PORT_RULE.matcher(serverPortText).matches()) {
            noticeAlert("请输入正确的端口号",Alert.AlertType.WARNING);
            return;
        }
        connectToServer();
    }

    @FXML
    void disConnectServerClick(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        disconnectFromServer();
    }


    /**
     * 断开连接
     */
    private void disconnectFromServer() {
        ActiveSession.toServerChannel.close();
        notice.setText("未连接");
        notice.setTextFill(Color.web("#787878"));
        flipConnectInfo(false);
        flipProxyConnectInfo(remotePort1, localPort1, connectProxy1, disconnectProxy1, connectStatus1, false);
        connectStatus1.setFill(Color.RED);
        flipProxyConnectInfo(remotePort2, localPort2, connectProxy2, disconnectProxy2, connectStatus2, false);
        connectStatus1.setFill(Color.RED);
        flipProxyConnectInfo(remotePort3, localPort3, connectProxy3, disconnectProxy3, connectStatus3, false);
        connectStatus1.setFill(Color.RED);
    }

    /**
     * 连接至服务端，并发送注册信息和监听返回信息
     */
    private void connectToServer() {
        if (ActiveSession.serverChannelActive()) {
            return;
        }
        notice.setText("连接中");
        ThreadPoolUtils.executeWork(() ->
                proxyClient.startClient(serverAddress.getText(), serverPort.getText(),
                        new ChannelInitializer<SocketChannel>() {
                            @Override
                            protected void initChannel(SocketChannel ch) throws Exception {
                                ChannelPipeline pipeline = ch.pipeline();
                                pipeline.addLast(new IdleStateHandler(60, 30, 0));
                                pipeline.addLast(new ProxyFrameDecoder());
                                pipeline.addLast(new ProxyMessageCodec());
                                pipeline.addLast(new ProxyClientHandler(serverToken.getText(), decodeType.getValue()));
                            }
                        }));

        try {
            startConnectListener();
        } catch (Exception e) {
            log.error("error {}", e.getMessage());
        }

    }

    private void startConnectListener() {
        if (listenThread != null) {
            return;
        }
        listenThread = Thread.startVirtualThread(() -> {
            while (true) {
                if (ThreadPoolUtils.executorRunning()) {
                    Platform.runLater(() -> {
                        flipConnectInfo(true);
                        disConnectServer.setDisable(true);
                        String text = notice.getText();
                        if (text.length() < 6) {
                            text += ".";
                        } else if (text.length() == 6) {
                            text = "连接中";
                        }
                        notice.setText(text);
                        notice.setTextFill(Color.BLUE);
                    });
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException e) {
                        throw new RuntimeException(e);
                    }
                    continue;
                } else if (!ActiveSession.serverChannelActive()) {
                    Platform.runLater(() -> {
                        notice.setText("已断开");
                        notice.setTextFill(Color.RED);
                        flipConnectInfo(false);
                        disconnectProxy(remotePort1, localPort1, connectProxy1, disconnectProxy1, connectStatus1);
                        connectStatus1.setFill(Color.RED);
                        disconnectProxy(remotePort2, localPort2, connectProxy2, disconnectProxy2, connectStatus2);
                        connectStatus1.setFill(Color.RED);
                        disconnectProxy(remotePort3, localPort3, connectProxy3, disconnectProxy3, connectStatus3);
                        connectStatus1.setFill(Color.RED);
                    });
                } else {
                    Platform.runLater(() -> {
                        notice.setText("已连接");
                        notice.setTextFill(Color.GREEN);
                        flipConnectInfo(true);
                    });
                }
                Set<Map.Entry<String, String>> entries = ActiveSession.connectStatusMap.entrySet();
                if (!entries.isEmpty()) {
                    Iterator<Map.Entry<String, String>> iterator = entries.iterator();
                    while (iterator.hasNext()) {
                        Map.Entry<String, String> next = iterator.next();
                        String key = next.getKey();
                        String value = next.getValue();
                        String[] splits = key.split(":");
                        String remoteProxyPort = splits[0];
                        String localProxyPort = splits[1];
                        if (localPort1.getText().equals(localProxyPort)) {
                            updateConnectStatus(value, connectStatus1, remotePort1,
                                    localPort1, connectProxy1, disconnectProxy1,
                                    remoteProxyPort, localProxyPort);
                        }
                        if (localPort2.getText().equals(localProxyPort)) {
                            updateConnectStatus(value, connectStatus2, remotePort2,
                                    localPort2, connectProxy2, disconnectProxy2,
                                    remoteProxyPort, localProxyPort);
                        }
                        if (localPort3.getText().equals(localProxyPort)) {
                            updateConnectStatus(value, connectStatus3, remotePort3,
                                    localPort3, connectProxy3, disconnectProxy3,
                                    remoteProxyPort, localProxyPort);
                        }
                        iterator.remove();
                    }
                }
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }

    private void updateConnectStatus(String value, Circle connectStatus, TextField remotePort,
                                     TextField localPort, Button connectProxy, Button disconnectProxy,
                                     String remoteProxyPort, String localProxyPort) {
        Platform.runLater(() -> {
            String noticeContent;
            if ("success".equals(value)) {
                connectStatus.setFill(Color.GREEN);
                String originRemotePort = remotePort.getText();
                if (!originRemotePort.equals(remoteProxyPort)) {
                    noticeContent = "远程端口 " + originRemotePort + " 已被占用,自动分配端口 " + remoteProxyPort + " ,连接已建立";
                    remotePort.setText(remoteProxyPort);
                } else {
                    noticeContent = "远程端口 " + originRemotePort + " 至本地端口 " + localProxyPort + " 连接已建立";
                }
                disconnectProxy.setVisible(true);
                disconnectProxy.setDisable(false);
            } else {
                connectStatus.setFill(Color.RED);
                noticeContent = "创建连接失败，错误信息:" + value;
                flipProxyConnectInfo(remotePort, localPort, connectProxy, disconnectProxy, connectStatus, false);
            }
            noticeAlert(noticeContent,Alert.AlertType.INFORMATION);
        });
    }

    /**
     * 连接信息是否可编辑
     *
     * @param flip
     */
    private void flipConnectInfo(boolean flip) {
        serverToken.setDisable(flip);
        serverAddress.setDisable(flip);
        serverPort.setDisable(flip);
        decodeType.setDisable(flip);
        connectServer.setDisable(flip);
        disConnectServer.setDisable(!flip);
    }

    private void noticeAlert(String noticeContent, Alert.AlertType alertType) {
        Alert alert = new Alert(alertType);
        alert.setTitle("notice");
        alert.setHeaderText(null);
        alert.setContentText(noticeContent);
        alert.showAndWait();
    }

    @FXML
    void decodeTypeChange(MouseEvent event) {

    }

    @FXML
    void decodeTypeClick(MouseEvent event) {

    }

    @FXML
    void disconnectProxy1Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        disconnectProxy(remotePort1, localPort1, connectProxy1, disconnectProxy1, connectStatus1);

    }

    private void disconnectProxy(TextField remotePort, TextField localPort, Button connectProxy,
                                 Button disconnectProxy, Circle connectStatus) {
        if(ActiveSession.serverChannelActive()) {
            //关闭本地通道
            String remoteChannelId = ActiveSession.removeLocalChannel(localPort.getText());
            //移除服务器端服务
            ProxyMessage connectMessage = new ProxyMessage();
            connectMessage.setMessageType(ProxyContants.MESSAGE_TYPE_DISCONNECT);
            //connectMessage.setRequestChannelId(StringUtil.isNullOrEmpty(remoteChannelId) ? "" : remoteChannelId);
            connectMessage.setConnectMessage(remotePort.getText());
            ActiveSession.toServerChannel.writeAndFlush(connectMessage);
        }
        flipProxyConnectInfo(remotePort, localPort, connectProxy, disconnectProxy, connectStatus, false);
        connectProxy.setVisible(true);
        disconnectProxy.setVisible(false);
        connectStatus.setFill(Color.RED);
    }

    void flipProxyConnectInfo(TextField remotePort, TextField localPort, Button connectProxy, Button disconnectProxy, Circle connectStatus, boolean flip) {
        remotePort.setDisable(flip);
        localPort.setDisable(flip);
        connectProxy.setDisable(flip);
        disconnectProxy.setDisable(flip);
        if (flip) {
            connectStatus.setFill(Color.YELLOW);
        }
    }

    @FXML
    void connectProxy1Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        connectProxy(remotePort1, localPort1, connectProxy1, disconnectProxy1, connectStatus1);
    }

    private void connectProxy(TextField remotePort, TextField localPort, Button connectProxy,
                              Button disconnectProxy, Circle connectStatus) {
        if (!ActiveSession.serverChannelActive()) {
            noticeAlert("请先连接至服务器",Alert.AlertType.WARNING);
            return;
        }
        String remotePortText = remotePort.getText();
        String localPortText = localPort.getText();
        if (!WindowContants.PORT_RULE.matcher(remotePortText).matches() ||
                !WindowContants.PORT_RULE.matcher(localPortText).matches()) {
            noticeAlert("请输入正确的端口号",Alert.AlertType.WARNING);
            return;
        }
        flipProxyConnectInfo(remotePort, localPort, connectProxy, disconnectProxy, connectStatus, true);
        ThreadPoolUtils.executeWork(() -> {
            try {
                //20250911 无需先启动本地服务，因为http类的代理都是短链接，连接上后没有请求一会就会断开
                //启动服务器端服务
                ProxyMessage connectMessage = new ProxyMessage();
                connectMessage.setMessageType(ProxyContants.MESSAGE_TYPE_CONNECT);
                connectMessage.setConnectMessage(remotePortText + ":" + localPortText);
                ActiveSession.toServerChannel.writeAndFlush(connectMessage);
            } catch (Exception e) {
                Platform.runLater(() -> {
                    flipProxyConnectInfo(remotePort, localPort, connectProxy, disconnectProxy, connectStatus, false);
                    connectStatus.setFill(Color.RED);
                    noticeAlert(e.getMessage(),Alert.AlertType.WARNING);
                });
                log.error("error {}", e.getMessage());
            }
        });
    }

    @FXML
    void disconnectProxy2Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        disconnectProxy(remotePort2, localPort2, connectProxy2, disconnectProxy2, connectStatus2);
    }

    @FXML
    void connectProxy2Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        connectProxy(remotePort2, localPort2, connectProxy2, disconnectProxy2, connectStatus2);
    }

    @FXML
    void disconnectProxy3Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        disconnectProxy(remotePort3, localPort3, connectProxy3, disconnectProxy3, connectStatus3);
    }

    @FXML
    void connectProxy3Click(MouseEvent event) {
        if (!WindowContants.BUTTON_CLICK_PRIMARY.equals(event.getButton().name())) {
            return;
        }
        connectProxy(remotePort3, localPort3, connectProxy3, disconnectProxy3, connectStatus3);
    }

    @FXML
    void localPort1Change(ActionEvent event) {

    }

    @FXML
    void remotePort1Change(ActionEvent event) {

    }

    @FXML
    void localPort2Change(ActionEvent event) {

    }

    @FXML
    void remotePort2Change(ActionEvent event) {

    }

    @FXML
    void localPort3Change(ActionEvent event) {

    }

    @FXML
    void remotePort3Change(ActionEvent event) {

    }

    @FXML
    void serverAddressChange(ActionEvent event) {

    }

    @FXML
    void serverPortChange(ActionEvent event) {

    }

    @FXML
    void serverTokenChange(ActionEvent event) {

    }
}
