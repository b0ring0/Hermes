package org.zhb.test.service;

import lombok.Data;
import org.zhb.test.Algorithm.Floyd_Warshall;
import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.ckks.Context;
import org.zhb.test.ckks.PublicKeys;
import org.zhb.test.ckks.SecretKey;
import org.zhb.test.pojo.Arrnode;
import org.zhb.test.pojo.DX;
import org.zhb.test.Omega.PK;
import org.zhb.test.Omega.SK;
import org.zhb.test.pojo.Arrlist;
import org.springframework.stereotype.Service;
import org.zhb.test.pojo.node;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class NavigationCacheService {
    // 用户ID -> (地图名称 -> 导航数据)
    private final ConcurrentHashMap<Integer, ConcurrentHashMap<String, NavigationData>> userMapCache = new ConcurrentHashMap<>();

    @Data
    public static class NavigationData {
        private final DX dx;
        private final Arrlist arrlist;
        private final Context context;
        private final SecretKey secretKey;
        private final PublicKeys publicKeys;
        private final ConcurrentHashMap<Long, Integer> i2i;
        private final ConcurrentHashMap<Long, Long> ii2i;
        private final ConcurrentHashMap<Long, Long> oi2i;
        private final CKKSHelper ckks;
        private final ConcurrentHashMap<Integer, node> apl;
        ConcurrentHashMap<Long, Arrnode>[] arrfromJSON;

        public NavigationData(DX dx, Arrlist arrlist, SecretKey sk, PublicKeys pk, Context mcontext,CKKSHelper ckks,
                            ConcurrentHashMap<Long, Integer> i2i,
                            ConcurrentHashMap<Long, Long> ii2i, 
                            ConcurrentHashMap<Long, Long> oi2i,

                            ConcurrentHashMap<Integer, node> apl,
                              ConcurrentHashMap<Long, Arrnode>[] arrfromJSON) {
            this.dx = dx;
            this.arrlist = arrlist;
            this.secretKey = sk;
            this.publicKeys = pk;
            this.ckks = ckks;
            this.i2i = i2i;
            this.ii2i = ii2i;
            this.oi2i = oi2i;
            this.context = mcontext;
            this.apl = apl;
            this.arrfromJSON = arrfromJSON;
        }
    }

    public NavigationData getNavigationData(Integer userId, String mapName) {
        return userMapCache
                .computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                .get(mapName);
    }

    public void cacheNavigationData(Integer userId, String mapName, NavigationData data) {
        userMapCache
                .computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                .put(mapName, data);
    }

    public void clearMapCache(Integer userId, String mapName) {
        if (userMapCache.containsKey(userId)) {
            userMapCache.get(userId).remove(mapName);
        }
    }
} 