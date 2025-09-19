package com.zzj.client.window;

import java.util.regex.Pattern;

public class WindowContants {

    /**
     * 网址正则
     */
    public static final Pattern ADDRESS = Pattern.compile("^(http|https)://[a-zA-Z0-9\\\\-\\\\.]+\\\\.[a-zA-Z]{2,3}(\\\\/\\\\S*)?$");
    /**
     * ipv4正则
     */
    public static final Pattern IPV4 = Pattern.compile("^(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");
    /**
     * 数字正则
     */
    public static final Pattern PORT_RULE = Pattern.compile("^\\d{2,5}");

    public static final String BUTTON_CLICK_PRIMARY = "PRIMARY";
}
