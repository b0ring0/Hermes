package org.zhb.test.pojo;

import java.math.BigInteger;
import java.util.ArrayList;

public class node {
    public long id;
    public BigInteger kv, rv;
    public int index;
    public int x;
    public int y;
    public ArrayList<Double> Dis = new ArrayList<>();
    public ArrayList<Integer> Neb = new ArrayList<>();


    public node() {

    }
    // show 方法返回所有属性信息的字符串
    public String show() {
        StringBuilder sb = new StringBuilder();
        sb.append("节点信息：\n");
        sb.append("ID: ").append(id).append("\n");

        sb.append("索引 (index): ").append(index).append("\n");
        sb.append("坐标 x: ").append(x).append("\n");
        sb.append("坐标 y: ").append(y).append("\n");



        return sb.toString();
    }

}
