package org.zhb.test.NSP;

import org.zhb.test.pojo.TokenNode;
import lombok.AllArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;

@Setter

@AllArgsConstructor
public class StopSet {
    public ArrayList<TokenNode> list = new ArrayList<>();

    public StopSet() {
        list = new ArrayList<>();
    }
    public void show() {
        System.out.println("StopSet列表内容如下：");
        for (TokenNode node : list) {
            System.out.println(node);

        }
    }
}
