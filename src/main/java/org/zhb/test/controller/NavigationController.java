package org.zhb.test.controller;

import edu.biu.scapi.exceptions.FactoriesException;
import org.apache.commons.io.FilenameUtils;
import org.dom4j.DocumentException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.zhb.test.Algorithm.Floyd_Warshall;
import org.zhb.test.NSP.EncGraph;
import org.zhb.test.NSP.EncNavigationImpl.HermesEncNavigation;
import org.zhb.test.NSP.getEncGraphFromJson;
import org.zhb.test.Omega.NewOmega;
import org.zhb.test.Omega.PK;
import org.zhb.test.Omega.SK;
import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.ckks.SecretKey;
import org.zhb.test.pojo.*;
import org.zhb.test.utils.JsonUtil;
import org.zhb.test.utils.OsmtoJson;
import org.zhb.test.utils.ThreadLocalUtil;
import org.zhb.test.service.NavigationCacheService;

import javax.crypto.IllegalBlockSizeException;
import java.io.IOException;
import java.math.BigInteger;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidParameterSpecException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.zhb.test.Algorithm.Floyd_Warshall.getPath;
import static org.zhb.test.utils.JsonUtil.*;
import static org.zhb.test.utils.ProcessList.getTokenList;

@RestController
@RequestMapping
@CrossOrigin
public class NavigationController {
    @Autowired
    private NavigationCacheService cacheService;

    @PostMapping("/selectMap")
    public ResponseEntity<Map<String, Object>> selectMap(@RequestBody Map<String, String> request) {
        System.out.println("地图开始加载");
        String mapname = request.get("mapname");
        Map<String, Object> map = ThreadLocalUtil.get();
        Integer userId = (Integer) map.get("id");
        
        try {
            // 准备数据结构
            ConcurrentHashMap<Long, Integer> i2i = new ConcurrentHashMap<>();
            ConcurrentHashMap<Long, Long> ii2i = new ConcurrentHashMap<>();
            ConcurrentHashMap<Long, Long> oi2i = new ConcurrentHashMap<>();
            
            // 构建文件路径
            mapname = FilenameUtils.getBaseName(mapname);
            String urlname = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\" + userId + "\\" + mapname;
            
            // 加载所有必要数据
            ConcurrentHashMap<Integer, node> apl = JsonUtil.getNodeList1(urlname + ".json", i2i, ii2i, oi2i);
            JsonUtil.getMapInJson(urlname, i2i, ii2i, oi2i);
            

            // 加载其他数据
            DX dx = new DX(JsonUtil.getDXformJSON(urlname + "\\DX.json"));
            ConcurrentHashMap<Long, Arrnode>[] arrfromJSON = getArrfromJSON(urlname + "\\ArrList.json");
            Arrlist arrlist = new Arrlist(arrfromJSON, ii2i);
            //SK sk = JsonUtil.GetSKFromJson(urlname + "\\pphsk.json");
            CKKSHelper ckks = new CKKSHelper(2, 4, 10, 20);
            ckks.loadContext(urlname);
            ckks.loadPublicKeys(urlname);
            ckks.loadSecretKey(urlname);
            ckks.getSecretKey().set_K(GetSKFromJson(urlname+"\\pphsk.json"));

            
            // 缓存数据
            NavigationCacheService.NavigationData navData = new NavigationCacheService.NavigationData(
                dx, arrlist, ckks.getSecretKey(), ckks.getPublicKeys(), ckks.getContext(),ckks,i2i, ii2i, oi2i,  apl,arrfromJSON  // 直接传入 apl
            );
            cacheService.cacheNavigationData(userId, mapname, navData);
            System.out.println("地图加载完毕");
            return ResponseEntity.ok(Map.of("status", "success", "message", "地图数据加载完成"));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.ok(Map.of("status", "error", "message", "地图数据加载失败"));
        }

    }

    @PostMapping("/navigation")
    public ResponseEntity<Map<String, Object>> SecureNavigation(@RequestBody NavigationRequest request) throws IllegalBlockSizeException, FactoriesException, NoSuchAlgorithmException, InvalidParameterSpecException, InvalidKeyException, IOException, DocumentException {
        System.out.println("navigation");
        String mapname = request.getMapname();
        ArrayList<Long> nodelist = request.getNodelist();
        Map<String, Object> map = ThreadLocalUtil.get();
        Integer userId = (Integer) map.get("id");
        
        // 获取缓存的导航数据
        mapname = FilenameUtils.getBaseName(mapname);
        String urlname = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\" + userId + "\\" + mapname;
        NavigationCacheService.NavigationData navData = cacheService.getNavigationData(userId, mapname);
        if (navData == null) {
            return ResponseEntity.ok(Map.of("status", "error", "message", "请先选择地图"));
        }
        CKKSHelper ckks = navData.getCkks();
        // 使用缓存的数据进行导航计算
        PRF_PRP_Hash pph = new PRF_PRP_Hash(ckks.getSecretKey());
        ArrayList<Long> query = new ArrayList<>(nodelist);
        
        // 生成查询令牌
        QueryTokenGen Gentoken = new QueryTokenGen(pph, query, navData.getIi2i());
        ArrayList<TokenNode> token = Gentoken.getData();
        ArrayList<TokenNode> res = new ArrayList<>();
        res.add(token.get(0));
        TokenNode[] list = getTokenList(token);

        getEncGraphFromJson geg = new getEncGraphFromJson(token, navData.getDx(), navData.getArrlist(), pph, navData.getPublicKeys(),navData.getContext());
        EncGraph eg = new EncGraph();
        eg.checkNodeSet();

        HermesEncNavigation navigation = new HermesEncNavigation(navData.getPublicKeys(), navData.getContext(),urlname);
        long time1 = System.currentTimeMillis();
        navigation.SecureNavigation(res, token.get(0), token.get(token.size()-1), list);
        long time2 = System.currentTimeMillis();
        long time3 = time2 - time1;
        res.add(token.get(token.size()-1));

        // 构建返回路径
        List<String> path = new ArrayList<>();



        ConcurrentHashMap<Integer, node> apl = navData.getApl();  // 直接从缓存获取 apl
        
//        // 构建导航路径
//        for(int i = 0; i < intArray.size()-1; i++) {
//            result += apl.get(intArray.get(i)).id + "->";
//            path.add(String.valueOf(apl.get(intArray.get(i)).id));
//            String path12 = pathlist.get(intArray.get(i)).get(intArray.get(i+1));
//            int[] road = getPath(path12);
//
//            if(!path12.equals("")) {
//                for(int n : road) {
//                    result += apl.get(n).id + "->";
//                    path.add(String.valueOf(apl.get(n).id));
//                }
//            }
//        }
        Retrieve.TestSetter(navData.getIi2i(), navData.getI2i(), navData.getDx(), navData.getArrfromJSON(), pph, navData.getOi2i(), navData.getPublicKeys(),navData.getContext());

        PathRecovery pathRecovery = Retrieve.getEncShortestDistanceAndShortestPath(res);

        //path.add(String.valueOf(apl.get(intArray.get(intArray.size()-1)).id));
        for (String item : pathRecovery.path){
            path.add(String.valueOf(apl.get(Integer.parseInt(item)).id));

        }

        long dist = Math.round(ckks.decrypt(pathRecovery.getDis()));
        // 返回响应
        Map<String, Object> response = new HashMap<>();

        double result = (double) time3 / 1000; // 转换为double进行除法运算


        String formatted = String.format("%.2f", result);
        if (!path.isEmpty()) {
            response.put("status", "success");
            response.put("path", path);
            response.put("dist",dist);
            response.put("time",formatted);
        } else {
            response.put("status", "error");
            response.put("message", "导航计算失败");
        }
        return ResponseEntity.ok(response);
    }
}
