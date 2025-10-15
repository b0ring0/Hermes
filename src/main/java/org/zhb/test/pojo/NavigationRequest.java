package org.zhb.test.pojo;

import java.util.ArrayList;

// 定义一个请求体类
public class NavigationRequest {
    private String mapname;
    private ArrayList<Long> nodelist;

    // 构造函数、Getter 和 Setter 方法
    public NavigationRequest() {}

    public NavigationRequest(String mapname, ArrayList<Long> nodelist) {
        this.mapname = mapname;
        this.nodelist = nodelist;
    }

    public String getMapname() {
        return mapname;
    }

    public void setMapname(String mapname) {
        this.mapname = mapname;
    }

    public ArrayList<Long> getNodelist() {
        return nodelist;
    }

    public void setNodelist(ArrayList<Long> nodelist) {
        this.nodelist = nodelist;
    }
}
