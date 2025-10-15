package org.zhb.test.Algorithm;

import org.zhb.test.pojo.node;
import org.dom4j.DocumentException;
import org.zhb.test.utils.JsonUtil;
import org.zhb.test.utils.OsmtoJson;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.zhb.test.utils.JsonUtil.WriteMapInJson;
import static org.zhb.test.utils.JsonUtil.getNodeList1;

public class Floyd_Warshall {

    private final double[][] graph1;
    private final ArrayList<ArrayList<String>> pathlist;
    private final int LEN;
    private final ConcurrentHashMap<Integer, node> apl;//节点数组
    private final ConcurrentHashMap<Long, Integer> Id2Index;
    private final int[][] graph;
    private final int min;

    public int getMinimumIndex(ConcurrentHashMap<Integer, node> apl) {
        int minIndex = Integer.MAX_VALUE;
        for (Integer index : apl.keySet()) {
            if (index < minIndex) {
                minIndex = index;
            }
        }
        return minIndex == Integer.MAX_VALUE? -1 : minIndex;
    }
    public Floyd_Warshall(ConcurrentHashMap<Integer, node> apl, ConcurrentHashMap<Long, Integer> i2i) {
        this.apl = apl;
        this.LEN = apl.size();
        graph1 = new double[LEN ][LEN ];
        graph = new int[LEN ][LEN ];
        pathlist = new ArrayList<>();
        Id2Index = i2i;
        min = getMinimumIndex(apl);
    }


    public double[][] getGraph1() {
        return graph1;
    }

    public int[][] getGraph() {
        return graph;
    }

    public ArrayList<ArrayList<String>> getPathlist() {
        return pathlist;
    }

    public void setup() {
        // 初始化
        for (int i = 0; i < LEN; i++) {
            ArrayList<String> tmplist = new ArrayList<>();
            for (int j = 0; j < LEN; j++) {
                graph1[i][j] = 20000000.0;
                tmplist.add("");
            }
            graph1[i][i] = 0.0;
            pathlist.add(tmplist);
        }

        // 正确处理所有邻居关系
        for (Map.Entry<Integer, node> entry : apl.entrySet()) {
            node ni = entry.getValue();
            int from = ni.index;

            for (int j = 0; j < ni.Neb.size(); j++) {
                int to = ni.Neb.get(j);
                double distance = ni.Dis.get(j);
                graph1[from][to] = distance;
                graph1[to][from] = distance;  // 确保双向连接
            }
        }

        // 添加连通性统计
        int directConnections = 0;
        int totalPairs = LEN * (LEN - 1) / 2;

        for (int i = 0; i < LEN; i++) {
            for (int j = i + 1; j < LEN; j++) {
                if (graph1[i][j] < 20000000.0) {
                    directConnections++;
                }
            }
        }

        System.out.println("\n=== 初始连通性统计 ===");
        System.out.println("直接连通的节点对数: " + directConnections);
        System.out.println("总节点对数: " + totalPairs);
        System.out.println("直接连通率: " + String.format("%.2f%%", (double)directConnections/totalPairs * 100));
    }
    private String reversePath(String path) {
        String[] nodes = path.split("->");
        StringBuilder reversedPath = new StringBuilder();
        for (int i = nodes.length - 1; i >= 0; i--) {
            reversedPath.append(nodes[i]).append("->");
        }
        return reversedPath.toString();
    }
    public void compute() {
        for (int k = 0; k < LEN; k++) {
            for (int i = 0; i < LEN; i++) {
                for (int j = 0; j < LEN; j++) {
                    if (graph1[i][k] >= 20000000 - 1 || graph1[k][j] >= 20000000 - 1) continue;
                    if (graph1[i][j] > (graph1[i][k] + graph1[k][j])) {
                        graph1[i][j] = graph1[i][k] + graph1[k][j];
                        graph1[j][i] = graph1[i][j];

                        // 重新拼接路径
                        String newPath = pathlist.get(i).get(k) + k + "->" + pathlist.get(k).get(j);
                        pathlist.get(i).set(j, newPath);
                        pathlist.get(j).set(i, reversePath(newPath));
                    }
                }
            }
        }

        for (int i = 0; i < LEN; i++) {
            for (int j = 0; j < LEN; j++) {
                graph[i][j] = (int) Math.round(graph1[i][j]);
            }
        }

        // 计算全局连通性
        int reachablePairs = 0;
        int totalPairs = LEN * (LEN - 1) / 2;

        for (int i = 0; i < LEN; i++) {
            for (int j = i + 1; j < LEN; j++) {
                if (graph1[i][j] < 20000000.0) {
                    reachablePairs++;
                }
            }
        }

        System.out.println("\n=== 全局连通性统计 ===");
        System.out.println("可达节点对数: " + reachablePairs);
        System.out.println("总节点对数: " + totalPairs);
        System.out.println("全局连通率: " + String.format("%.2f%%", (double)reachablePairs/totalPairs * 100));
    }


    public String getPath(int i, int j) {
        return pathlist.get(i).get(j);
    }

    public static int[] getPath(String path) {
        String[] str = path.split("->");
        int[] res = new int[str.length];
        for (int i = 0; i < res.length; i++) {
            if ("".equals(str[i])) {
                continue;
            }
            res[i] = Integer.parseInt(str[i]);
        }
        return res;
    }

    public static void main(String[] args) throws DocumentException, IOException {
    }
}
