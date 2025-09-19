package com.zzj.client;


import com.zzj.client.system.session.ActiveSession;
import com.zzj.client.utils.ThreadPoolUtils;
import com.zzj.client.window.StartClient;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
public class StartClientStage extends Application {

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() throws Exception {

    }

    @Override
    public void start(Stage stage) throws Exception {
        stage.setTitle("zzj-proxy-client");
        stage.getIcons().add(new Image("static/images/logo.png"));
        stage.initStyle(StageStyle.DECORATED);
        stage.setResizable(false);
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/proxy-client.fxml"));
        stage.setScene(new Scene(root));
        closeConfirm(stage);
        stage.show();
    }

    private void closeConfirm(Stage stage) {
        //操作系统默认关闭取消
        Platform.setImplicitExit(false);
        //点击关闭按钮时执行
        stage.setOnCloseRequest(e -> {
            e.consume();
            Alert comfirm = new Alert(Alert.AlertType.CONFIRMATION);
            comfirm.setTitle("退出");
            comfirm.setHeaderText(null);
            comfirm.setContentText("是否确认断开所有连接并退出?");
            Optional<ButtonType> buttonType = comfirm.showAndWait();
            if (ButtonType.OK.equals(buttonType.get())) {
                //仅退出窗口
                //stage.close();
                ThreadPoolUtils.terminateExecutor();
                ActiveSession.closeAllLocalChannel();
                Platform.exit();
            }
        });
    }

    @Override
    public void stop() throws Exception {

    }
}
