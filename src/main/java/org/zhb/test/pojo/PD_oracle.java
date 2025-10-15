package org.zhb.test.pojo;
import org.zhb.test.Algorithm.Floyd_Warshall;

public class PD_oracle {
    private final PD_Oracle_node[][] data;
    public int LEN;

    public PD_oracle(int l, Floyd_Warshall fw) {
        LEN = l;
        data = new PD_Oracle_node[LEN][LEN];
        for (int i = 0; i < LEN; i++) {
            for (int j = 0; j < LEN; j++) {
                data[i][j] = new PD_Oracle_node();
                data[i][j].shortDistance = fw.getGraph()[i][j];
                if (fw.getPathlist().get(i).get(j).length() == 0) {
                    data[i][j].pd_pointlist = "";
                } else {
                    data[i][j].pd_pointlist = fw.getPathlist().get(i).get(j);
                }
            }
        }
    }


    public PD_Oracle_node find(int id1, int id2) {
        return data[id1][id2];
    }


}
