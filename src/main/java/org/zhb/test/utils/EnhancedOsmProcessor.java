package org.zhb.test.utils;

import org.dom4j.Element;

import java.util.*;
import java.util.stream.Collectors;

public class EnhancedOsmProcessor {
    // 道路分级定义
    public static final Map<String, Integer> ROAD_HIERARCHY = new HashMap<>() {{
        // 主干道系统
        put("motorway", 1);
        put("trunk", 2);
        put("primary", 3);
        // 次干道系统
        put("secondary", 4);
        put("tertiary", 5);
        put("unclassified", 6);
        // 支路系统
        put("residential", 7);
        put("service", 8);
        // 慢行系统
        put("footway", 9);
        put("cycleway", 10);
        put("path", 11);
    }};

    // 道路权重定义
    public static final Map<String, Double> ROAD_WEIGHTS = new HashMap<>() {{
        put("motorway", 0.8);     // 高速路优先级最高
        put("trunk", 0.85);
        put("primary", 0.9);
        put("secondary", 1.0);
        put("tertiary", 1.1);
        put("residential", 1.2);
        put("service", 1.3);
        put("footway", 2.0);
    }};

    // 设施连接规则
    private static class FacilityRule {
        final double maxDistance;
        final List<String> allowedRoadTypes;
        final double weight;

        FacilityRule(double maxDistance, List<String> allowedRoadTypes, double weight) {
            this.maxDistance = maxDistance;
            this.allowedRoadTypes = allowedRoadTypes;
            this.weight = weight;
        }
    }

    private static final Map<String, FacilityRule> FACILITY_RULES = new HashMap<>() {{
        put("bus_stop", new FacilityRule(30.0, 
            Arrays.asList("residential", "secondary"), 1.2));
        put("subway_entrance", new FacilityRule(50.0, 
            Arrays.asList("footway", "pedestrian"), 1.0));
        put("hospital", new FacilityRule(100.0, 
            Arrays.asList("primary", "secondary"), 0.8));
        put("school", new FacilityRule(50.0, 
            Arrays.asList("residential", "footway"), 1.1));
    }};

    // 路网质量参数
    private static final double MAX_REASONABLE_DISTANCE = 200.0; // 米
    private static final double MAX_TURN_ANGLE = 120.0; // 度
    private static final double MIN_DENSITY = 0.5; // 每平方公里的最小道路密度
    private static final double MAX_DENSITY = 5.0; // 每平方公里的最大道路密度

    // 数据结构
    private final Map<Long, Map<String, Object>> nodeMap;
    private final Map<Long, String> nodeTypes;
    private final List<Way> ways;
    private final Set<Intersection> intersections;

    public EnhancedOsmProcessor() {
        this.nodeMap = new HashMap<>();
        this.nodeTypes = new HashMap<>();
        this.ways = new ArrayList<>();
        this.intersections = new HashSet<>();
    }

    // 内部类定义
    private static class Way {
        final long id;
        final String type;
        final List<Long> nodes;
        final Map<String, String> tags;

        Way(long id, String type) {
            this.id = id;
            this.type = type;
            this.nodes = new ArrayList<>();
            this.tags = new HashMap<>();
        }
    }

    private static class Intersection {
        final long id;
        final Set<String> roadTypes;
        final List<Long> connectedNodes;

        Intersection(long id) {
            this.id = id;
            this.roadTypes = new HashSet<>();
            this.connectedNodes = new ArrayList<>();
        }
    }

    // 处理OSM数据
    public void processOsmData(Element root) {
        // 第一遍：收集节点
        collectNodes(root);
        // 第二遍：处理道路
        processWays(root);
        // 第三遍：处理设施
        processFacilities(root);
        // 最后：验证和优化网络
        validateAndOptimizeNetwork();
    }

    // 1. 节点收集方法
    private void collectNodes(Element root) {
        System.out.println("开始收集节点...");
        for (Iterator<Element> it = root.elementIterator(); it.hasNext();) {
            Element element = it.next();
            if (element.getName().equals("node")) {
                Long id = Long.parseLong(element.attributeValue("id"));
                Double lat = Double.parseDouble(element.attributeValue("lat"));
                Double lon = Double.parseDouble(element.attributeValue("lon"));
                
                // 创建节点基本信息
                Map<String, Object> nodeInfo = new HashMap<>();
                nodeInfo.put("LAT", lat);
                nodeInfo.put("LON", lon);
                nodeInfo.put("Neighbor", new ArrayList<Long>());
                nodeInfo.put("Distance", new ArrayList<Double>());
                nodeInfo.put("RoadTypes", new HashSet<String>());
                
                // 处理节点标签
                for (Iterator<Element> tagIt = element.elementIterator(); tagIt.hasNext();) {
                    Element tag = tagIt.next();
                    if (tag.getName().equals("tag")) {
                        String k = tag.attributeValue("k");
                        String v = tag.attributeValue("v");
                        nodeInfo.put(k, v);
                        
                        // 识别设施类型
                        if (FACILITY_RULES.containsKey(v)) {
                            nodeTypes.put(id, v);
                        }
                    }
                }
                
                nodeMap.put(id, nodeInfo);
            }
        }
        System.out.println("节点收集完成，共收集 " + nodeMap.size() + " 个节点");
    }

    // 2. 道路处理方法
    private void processWays(Element root) {
        System.out.println("开始处理道路...");
        Map<Long, Integer> nodeUsageCount = new HashMap<>();
        
        for (Iterator<Element> it = root.elementIterator(); it.hasNext();) {
            Element element = it.next();
            if (element.getName().equals("way")) {
                String roadType = null;
                Way way = null;
                
                // 首先确定道路类型
                for (Iterator<Element> tagIt = element.elementIterator(); tagIt.hasNext();) {
                    Element tag = tagIt.next();
                    if (tag.getName().equals("tag") && tag.attributeValue("k").equals("highway")) {
                        roadType = tag.attributeValue("v");
                        break;
                    }
                }
                
                if (roadType != null && ROAD_HIERARCHY.containsKey(roadType)) {
                    way = new Way(Long.parseLong(element.attributeValue("id")), roadType);
                    
                    // 收集道路节点
                    for (Iterator<Element> ndIt = element.elementIterator(); ndIt.hasNext();) {
                        Element nd = ndIt.next();
                        if (nd.getName().equals("nd")) {
                            Long nodeId = Long.parseLong(nd.attributeValue("ref"));
                            way.nodes.add(nodeId);
                            nodeUsageCount.merge(nodeId, 1, Integer::sum);
                            
                            // 更新节点的道路类型信息
                            @SuppressWarnings("unchecked")
                            Set<String> nodeRoadTypes = (Set<String>) nodeMap.get(nodeId).get("RoadTypes");
                            nodeRoadTypes.add(roadType);
                        }
                    }
                    
                    // 处理道路连接
                    processWayConnections(way);
                    ways.add(way);
                }
            }
        }
        
        // 识别交叉点
        identifyIntersections(nodeUsageCount);
        System.out.println("道路处理完成，共处理 " + ways.size() + " 条道路");
    }

    // 3. 处理道路连接
    private void processWayConnections(Way way) {
        if (way.nodes.size() < 2) return;
        
        double roadWeight = ROAD_WEIGHTS.getOrDefault(way.type, 1.0);
        
        for (int i = 0; i < way.nodes.size() - 1; i++) {
            Long currentNode = way.nodes.get(i);
            Long nextNode = way.nodes.get(i + 1);
            
            if (nodeMap.containsKey(currentNode) && nodeMap.containsKey(nextNode)) {
                // 计算实际距离
                double distance = calculateDistance(
                    (Double) nodeMap.get(currentNode).get("LAT"),
                    (Double) nodeMap.get(currentNode).get("LON"),
                    (Double) nodeMap.get(nextNode).get("LAT"),
                    (Double) nodeMap.get(nextNode).get("LON")
                );
                
                // 应用道路权重
                double weightedDistance = distance * roadWeight;
                
                // 添加连接
                addConnection(currentNode, nextNode, weightedDistance);
            }
        }
    }

    // 4. 设施处理方法
    private void processFacilities(Element root) {
        System.out.println("开始处理设施...");
        int facilityConnections = 0;
        
        for (Map.Entry<Long, String> entry : nodeTypes.entrySet()) {
            Long facilityId = entry.getKey();
            String facilityType = entry.getValue();
            FacilityRule rule = FACILITY_RULES.get(facilityType);
            
            if (rule != null) {
                // 寻找最近的合适道路连接点
                Long bestNode = findBestConnection(facilityId, rule);
                if (bestNode != null) {
                    double distance = calculateDistance(
                        (Double) nodeMap.get(facilityId).get("LAT"),
                        (Double) nodeMap.get(facilityId).get("LON"),
                        (Double) nodeMap.get(bestNode).get("LAT"),
                        (Double) nodeMap.get(bestNode).get("LON")
                    );
                    
                    addConnection(facilityId, bestNode, distance * rule.weight);
                    facilityConnections++;
                }
            }
        }
        
        System.out.println("设施处理完成，添加了 " + facilityConnections + " 个设施连接");
    }

    // 5. 网络验证和优化
    public void validateAndOptimizeNetwork() {
        System.out.println("开始网络验证和优化...");
        
        // 连通性检查
        checkConnectivity();
        
        // 密度检查
        checkDensity();
        
        // 转角合理性检查
        checkTurnAngles();
        
        // 打印统计信息
        printNetworkStatistics();
    }

    // 辅助方法
    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // 地球半径（千米）
        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c * 1000; // 转换为米
    }

    private void addConnection(Long fromNode, Long toNode, double distance) {
        // 获取邻居列表
        @SuppressWarnings("unchecked")
        List<Long> neighbors = (List<Long>) nodeMap.get(fromNode).get("Neighbor");
        @SuppressWarnings("unchecked")
        List<Double> distances = (List<Double>) nodeMap.get(fromNode).get("Distance");
        
        // 添加连接
        if (!neighbors.contains(toNode)) {
            neighbors.add(toNode);
            distances.add(distance);
        }
    }

    // 1. 连通性检查
    private void checkConnectivity() {
        System.out.println("检查网络连通性...");
        
        // 使用并查集检查连通性
        Map<Long, Long> unionFind = new HashMap<>();
        Set<Long> allNodes = new HashSet<>(nodeMap.keySet());
        
        // 初始化并查集
        for (Long nodeId : allNodes) {
            unionFind.put(nodeId, nodeId);
        }
        
        // 合并连通的节点
        for (Long nodeId : allNodes) {
            @SuppressWarnings("unchecked")
            List<Long> neighbors = (List<Long>) nodeMap.get(nodeId).get("Neighbor");
            for (Long neighbor : neighbors) {
                union(unionFind, nodeId, neighbor);
            }
        }
        
        // 统计连通分量
        Map<Long, Set<Long>> components = new HashMap<>();
        for (Long nodeId : allNodes) {
            Long root = find(unionFind, nodeId);
            components.computeIfAbsent(root, k -> new HashSet<>()).add(nodeId);
        }
        
        System.out.println("发现 " + components.size() + " 个连通分量");
        if (components.size() > 1) {
            System.out.println("警告：网络不是完全连通的！");
            // 打印每个连通分量的大小
            components.forEach((root, nodes) -> 
                System.out.println("连通分量大小: " + nodes.size() + " 节点"));
        }
    }

    // 并查集辅助方法
    private Long find(Map<Long, Long> unionFind, Long x) {
        if (!unionFind.get(x).equals(x)) {
            unionFind.put(x, find(unionFind, unionFind.get(x)));
        }
        return unionFind.get(x);
    }

    private void union(Map<Long, Long> unionFind, Long x, Long y) {
        Long rootX = find(unionFind, x);
        Long rootY = find(unionFind, y);
        if (!rootX.equals(rootY)) {
            unionFind.put(rootX, rootY);
        }
    }

    // 2. 密度检查
    private void checkDensity() {
        System.out.println("检查路网密度...");
        
        // 计算边界框
        double minLat = Double.MAX_VALUE, maxLat = -Double.MAX_VALUE;
        double minLon = Double.MAX_VALUE, maxLon = -Double.MAX_VALUE;
        
        for (Map<String, Object> node : nodeMap.values()) {
            double lat = (Double) node.get("LAT");
            double lon = (Double) node.get("LON");
            minLat = Math.min(minLat, lat);
            maxLat = Math.max(maxLat, lat);
            minLon = Math.min(minLon, lon);
            maxLon = Math.max(maxLon, lon);
        }
        
        // 计算区域面积（平方公里）
        double areaKm2 = calculateArea(minLat, minLon, maxLat, maxLon);
        
        // 计算总路网长度
        double totalRoadLength = calculateTotalRoadLength();
        
        // 计算密度
        double density = totalRoadLength / areaKm2;
        
        System.out.println(String.format("路网密度: %.2f 公里/平方公里", density));
        if (density < MIN_DENSITY) {
            System.out.println("警告：路网密度过低");
        } else if (density > MAX_DENSITY) {
            System.out.println("警告：路网密度过高");
        }
    }

    // 3. 转角检查
    private void checkTurnAngles() {
        System.out.println("检查转角合理性...");
        int sharpTurns = 0;
        
        for (Way way : ways) {
            if (way.nodes.size() < 3) continue;
            
            for (int i = 0; i < way.nodes.size() - 2; i++) {
                Long node1 = way.nodes.get(i);
                Long node2 = way.nodes.get(i + 1);
                Long node3 = way.nodes.get(i + 2);
                
                double angle = calculateTurnAngle(node1, node2, node3);
                
                if (angle < MAX_TURN_ANGLE) {
                    sharpTurns++;
                    System.out.println(String.format("发现急转弯 (%.2f°) 在节点 %d", angle, node2));
                }
            }
        }
        
        System.out.println("发现 " + sharpTurns + " 个潜在的急转弯");
    }

    // 4. 寻找最佳连接点
    private Long findBestConnection(Long facilityId, FacilityRule rule) {
        Long bestNode = null;
        double minDistance = Double.MAX_VALUE;
        
        Map<String, Object> facilityInfo = nodeMap.get(facilityId);
        double facilityLat = (Double) facilityInfo.get("LAT");
        double facilityLon = (Double) facilityInfo.get("LON");
        
        // 遍历所有节点寻找最佳连接点
        for (Map.Entry<Long, Map<String, Object>> entry : nodeMap.entrySet()) {
            Long nodeId = entry.getKey();
            Map<String, Object> nodeInfo = entry.getValue();
            
            // 跳过设施本身
            if (nodeId.equals(facilityId)) continue;
            
            // 检查道路类型是否符合要求
            @SuppressWarnings("unchecked")
            Set<String> nodeRoadTypes = (Set<String>) nodeInfo.get("RoadTypes");
            boolean hasValidRoadType = nodeRoadTypes.stream()
                .anyMatch(rule.allowedRoadTypes::contains);
                
            if (!hasValidRoadType) continue;
            
            // 计算距离
            double distance = calculateDistance(
                facilityLat, facilityLon,
                (Double) nodeInfo.get("LAT"),
                (Double) nodeInfo.get("LON")
            );
            
            // 更新最佳连接点
            if (distance < minDistance && distance <= rule.maxDistance) {
                minDistance = distance;
                bestNode = nodeId;
            }
        }
        
        return bestNode;
    }

    // 5. 识别交叉点
    private void identifyIntersections(Map<Long, Integer> nodeUsageCount) {
        System.out.println("识别交叉点...");
        
        for (Map.Entry<Long, Integer> entry : nodeUsageCount.entrySet()) {
            if (entry.getValue() >= 2) {  // 节点被多条道路使用
                Long nodeId = entry.getKey();
                Intersection intersection = new Intersection(nodeId);
                
                // 收集交叉点的道路类型
                @SuppressWarnings("unchecked")
                Set<String> roadTypes = (Set<String>) nodeMap.get(nodeId).get("RoadTypes");
                intersection.roadTypes.addAll(roadTypes);
                
                // 收集连接的节点
                @SuppressWarnings("unchecked")
                List<Long> neighbors = (List<Long>) nodeMap.get(nodeId).get("Neighbor");
                intersection.connectedNodes.addAll(neighbors);
                
                intersections.add(intersection);
            }
        }
        
        System.out.println("识别出 " + intersections.size() + " 个交叉点");
    }

    // 6. 打印网络统计信息
    private void printNetworkStatistics() {
        System.out.println("\n=== 路网统计信息 ===");
        System.out.println("总节点数: " + nodeMap.size());
        System.out.println("总道路数: " + ways.size());
        System.out.println("交叉点数: " + intersections.size());
        
        // 统计各类型道路
        Map<String, Integer> roadTypeCounts = new HashMap<>();
        for (Way way : ways) {
            roadTypeCounts.merge(way.type, 1, Integer::sum);
        }
        
        System.out.println("\n道路类型统计:");
        roadTypeCounts.forEach((type, count) -> 
            System.out.println(type + ": " + count));
        
        // 统计设施
        System.out.println("\n设施统计:");
        Map<String, Long> facilityCounts = nodeTypes.values().stream()
            .collect(Collectors.groupingBy(type -> type, Collectors.counting()));
        facilityCounts.forEach((type, count) ->
            System.out.println(type + ": " + count));
    }

    // 辅助计算方法
    private double calculateArea(double minLat, double minLon, double maxLat, double maxLon) {
        double width = calculateDistance(minLat, minLon, minLat, maxLon) / 1000.0;  // 转换为公里
        double height = calculateDistance(minLat, minLon, maxLat, minLon) / 1000.0;
        return width * height;
    }

    private double calculateTotalRoadLength() {
        double totalLength = 0.0;
        for (Way way : ways) {
            for (int i = 0; i < way.nodes.size() - 1; i++) {
                Map<String, Object> node1 = nodeMap.get(way.nodes.get(i));
                Map<String, Object> node2 = nodeMap.get(way.nodes.get(i + 1));
                totalLength += calculateDistance(
                    (Double) node1.get("LAT"), (Double) node1.get("LON"),
                    (Double) node2.get("LAT"), (Double) node2.get("LON")
                ) / 1000.0;  // 转换为公里
            }
        }
        return totalLength;
    }

    private double calculateTurnAngle(Long node1, Long node2, Long node3) {
        Map<String, Object> p1 = nodeMap.get(node1);
        Map<String, Object> p2 = nodeMap.get(node2);
        Map<String, Object> p3 = nodeMap.get(node3);
        
        double angle1 = Math.atan2(
            (Double) p2.get("LAT") - (Double) p1.get("LAT"),
            (Double) p2.get("LON") - (Double) p1.get("LON")
        );
        
        double angle2 = Math.atan2(
            (Double) p3.get("LAT") - (Double) p2.get("LAT"),
            (Double) p3.get("LON") - (Double) p2.get("LON")
        );
        
        double angle = Math.abs(Math.toDegrees(angle2 - angle1));
        return angle > 180 ? 360 - angle : angle;
    }

    // 添加获取方法
    public Map<Long, Map<String, Object>> getNodeMap() {
        return nodeMap;
    }

    public Map<Long, String> getNodeTypes() {
        return nodeTypes;
    }

    public List<Way> getWays() {
        return ways;
    }

    public Set<Intersection> getIntersections() {
        return intersections;
    }
} 