package org.zhb.test.NSP.EncNavigationImpl;


import org.zhb.test.NSP.EncNavigation;
import org.zhb.test.NSP.StopSet;

import org.zhb.test.Proxy.CT;

import org.zhb.test.pojo.TokenNode;
import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.ckks.Ciphertext;
import org.zhb.test.ckks.Context;
import org.zhb.test.ckks.PublicKeys;
import org.zhb.test.utils.JsonUtil;

import lombok.AllArgsConstructor;
import lombok.SneakyThrows;

import java.io.IOException;
import java.math.BigInteger;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

import static org.zhb.test.NSP.EncNavigationTools.*;

/**
 * The type Hermas enc navigation.
 */
@AllArgsConstructor
public class HermesEncNavigation implements EncNavigation {
    /**
     * The Ram.
     */
    Random ram = new Random();
    private PublicKeys pk;
    private CT ct;
    private Context context;
    //private NewOmega omega;
    private CKKSHelper ckks;
    public HermesEncNavigation(PublicKeys pk,Context mcontext,String skpath) throws IOException {
        this.pk = pk;
        this.context = mcontext;
        System.out.println("SKPATH:   "+skpath);
        ct = new CT(pk,context,skpath);
//        omega = new NewOmega();
//        omega.SetByPk(pk);
        ckks = new CKKSHelper(2, 4, 10, 20);
        ckks.SetContext(context);
        ckks.SetPublicKeys(this.pk);
        SetNavigation(pk,ct,context);
    }

    //Some Enumerate
    @SneakyThrows
    public static void main(String[] args) {
    /*    NewOmega omega = new NewOmega();
        PK pk = omega.getPK("C:\\Users\\zhb\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources\\PK.json");
        omega.SetByPk(pk);
        EncGraph.nodeSet = EncGraph.getNodeSetFromJson("C:\\Users\\zhb\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources\\EncGraph.json", pk);
        CT ct1 = new CT();

        SetNavigation(pk,ct1);
        EncNavigation navigation = new HermesEncNavigation(pk);
        ArrayList<TokenNode> tokenNodeArrayList = JsonUtil.getTokens("C:\\Users\\zhb\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources\\token.json");

        StopSet stopSet = new StopSet();

        stopSet.list.addAll(tokenNodeArrayList);
        stopSet.list.remove(tokenNodeArrayList.get(0));
        stopSet.list.remove(tokenNodeArrayList.get(1));

        ArrayList<TokenNode> res = new ArrayList<>();
        res.add(tokenNodeArrayList.get(0));
        TokenNode[] list = new TokenNode[stopSet.list.size()];
        for (int i = 0; i < list.length; i++) {
            list[i] = stopSet.list.get(i);
        }
        ArrayList<TokenNode> zzz = new ArrayList<>(tokenNodeArrayList);
        long sns = System.currentTimeMillis();
        navigation.SecureNavigation(res, tokenNodeArrayList.get(0), tokenNodeArrayList.get(1), pk, list);
        long sne = System.currentTimeMillis();
        System.out.println("(sne-sns) = " + (sne - sns));
        res.add(tokenNodeArrayList.get(1));
        QueryTokenGen.writeJsonToken("C:\\Users\\zhb\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources\\result.json",res);
//        ArrayList<TokenNode> res = navigation.SecureNavigation(pk, tokenNodeArrayList);
        System.out.println("res.size() = " + res.size());
        System.out.println("Times.alltimes = " + Times.alltimes);
        System.out.println("Times.time234 = " + Times.time234/36);
        System.out.println("Times.timePPT = " + Times.timePPT/16);
        System.out.println("Times.timeEnc(5) = " + Times.timeEnc/23);
        System.out.println("Times.timeMulR(6) = " + Times.timeMulR/50);
        System.out.println("Times.timeEnum(8) = " + Times.timeEnum/23);*/

    }




    @Override
    @SneakyThrows
    public void SecureNavigation(ArrayList<TokenNode> res, TokenNode Is, TokenNode Id, TokenNode[] list) throws NoSuchAlgorithmException, IOException {
        TokenNode Idnew = Id;
        TokenNode Isnew = Is;

        if(Is.id==Id.id){
            System.out.println("111");
            ArrayList<TokenNode> temp = new ArrayList<TokenNode>();
            for(TokenNode t : list){
                temp.add(t);
            }

            Isnew = getAlwaysToNearestPoint(Is,Id,temp);
        }
        long daohangstart = System.currentTimeMillis();
        // 创建独立的结果列表
        ArrayList<TokenNode> resLow = new ArrayList<>();
        ArrayList<TokenNode> resMid = new ArrayList<>();
        ArrayList<TokenNode> resHigh = new ArrayList<>();

        // 分组和桥接点计算
        StopSet[] grouping = SecureGrouping(Isnew, Id, new ArrayList<>(List.of(list)));
        StopSet PLow = grouping[0];
        System.out.println("Plow");
        PLow.show();
        StopSet PMid = grouping[1];
        System.out.println("PMid");
        PMid.show();
        System.out.println("PHigh");
        StopSet PHigh = grouping[2];
        PHigh.show();
        TokenNode[] bridging = SecureBridging(Isnew, Id, PMid, PHigh);
        TokenNode Ib1 = bridging[0];
        TokenNode Ib2 = bridging[1];
        System.out.println("Ib1:  "+Ib1);
        System.out.println("Ib2:  "+Ib2);
        System.out.println("开始执行上中下导航");
        // 并行执行下部分和中部分导航

        TokenNode finalIsnew = Isnew;
        CompletableFuture<Void> lowPathFuture = CompletableFuture.runAsync(() -> {
            if (!PLow.list.isEmpty()) {
                try {
                    System.out.println("下导航");
                    processLowPath(resLow, finalIsnew, Ib1, PLow, finalIsnew,Id);
                } catch (NoSuchAlgorithmException | IOException e) {
                    throw new RuntimeException(e);
                }
            }
        });

        CompletableFuture<Void> midPathFuture = CompletableFuture.runAsync(() -> {
            if (!PMid.list.isEmpty()) {
                try {
                    processMidPath(resMid, Ib1, Ib2, PMid);
                } catch (NoSuchAlgorithmException | IOException e) {
                    // 记录异常信息

                    // 或者抛出运行时异常
                    throw new RuntimeException("处理中间路径失败", e);
                }
            }
        });

        // 等待下部分和中部分完成
        CompletableFuture.allOf(lowPathFuture, midPathFuture).join();

        // 获取中部分的最后一个点作为上部分的起点
        TokenNode highStartPoint = resMid.isEmpty() ? Ib2 : resMid.get(resMid.size() - 1);

        // 执行上部分导航
        if (!PHigh.list.isEmpty()) {
            try {
                processHighPath(resHigh, highStartPoint, Isnew,Id, PHigh,  Ib1);
            } catch (NoSuchAlgorithmException e) {
                throw new RuntimeException(e);
            }
        }
        System.out.println("resLow:   "+resLow);
        System.out.println("resMid:   "+resMid);
        System.out.println("resHigh:   "+resHigh);
        // 合并结果
        res.addAll(resLow);    // 添加下部分路径
        res.addAll(resMid);    // 添加中部分路径
        res.addAll(resHigh);   // 添加上部分路径

        long daohangend = System.currentTimeMillis();
        long daohangtime = daohangend - daohangstart;
        System.out.println("导航花费时间为：" + daohangtime);
    }

    // 处理上部分路径的方法
    private void processLowPath(ArrayList<TokenNode> resLow, TokenNode ICs, TokenNode Ib1,
                                StopSet PLow, TokenNode Is, TokenNode Id) throws NoSuchAlgorithmException, IOException {
        System.out.println("It`s SN");
        System.out.println("res.size() = " + resLow.size());
        System.out.println("res：    :" + resLow);
//        Element esp = omega.Enc(new BigInteger("0"));


//        StopSet[] grouping = SecureGrouping(Is, Id, new ArrayList<>(List.of(new TokenNode[]{Ib1})));
        StopSet PRightSemi ;
        StopSet PLeftSemi;
        StopSet PLeft = new StopSet(), PRight = new StopSet();

        //将low节点分到左右边
        System.out.println("开始分节点左右");
        System.out.println("Is:   "+Is.id);
        System.out.println("Id:   "+Id.id);
        for (TokenNode node : PLow.list) {
            if (SecureOrienting(Is, Id, node) == LEFT) {
                PLeft.list.add(node);
                System.out.println("这个节点在左边"+node);
            } else {
                PRight.list.add(node);
                System.out.println("这个节点在右边"+node);
            }
        }

        if (SecureOrienting(Is, Id, Ib1) == LEFT) {
            if (PRight.list.size() == 1) {
                resLow.add(PRight.list.get(0));
            } else if (PRight.list.size() > 1) {
                StopSet[] sets = SecureSplitting(ICs, Ib1, PRight);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                resLow.add(SecureScanning(ICs, Id, Ib1, PLeftSemi, PRightSemi, LEFT));
            } else {
                StopSet[] sets = SecureSplitting(ICs, Ib1, PLeft);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                resLow.add(SecureScanning(ICs, Id, Ib1, PLeftSemi, PRightSemi, LEFT));
            }
        } else {
            if (PLeft.list.size() == 1) {
                resLow.add(PLeft.list.get(0));
            } else if (PLeft.list.size() > 1) {
                StopSet[] sets = SecureSplitting(ICs, Ib1, PLeft);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                resLow.add(SecureScanning(ICs, Id, Ib1, PLeftSemi, PRightSemi, RIGHT));
            } else {
                StopSet[] sets = SecureSplitting(ICs, Ib1, PRight);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                resLow.add(SecureScanning(ICs, Id, Ib1, PLeftSemi, PRightSemi, RIGHT));
            }
        }

        if (PLow.list.size() > 1) {
            //resLow.add(resLow.get(resLow.size() - 1));
            ICs = resLow.get(resLow.size() - 1);
            System.out.println("ICs:  "+ICs.id);
            System.out.println("Ib1:  "+Ib1.id);
            System.out.println("Is:  "+Is.id);
            System.out.println("Id:  "+Id.id);
            PLow.list.remove(resLow.get(resLow.size() - 1));
            System.out.println("PLow.list.size() = " + PLow.list.size());
            for(TokenNode t : PLow.list){
                System.out.println(t);
            }
            //processLowPath(resLow, ICs, Ib1, PLow, ICs, Id);
            //HermesEncNavigation navigation = new HermesEncNavigation(ckks.getPublicKeys(),ckks.getContext());
            TokenNode[] more= new TokenNode[PLow.list.size()];
            for(int i =0;i<PLow.list.size();i++){
                more[i] = PLow.list.get(i);
            }
            SecureNavigation(resLow, resLow.get(resLow.size()-1), Id, more);
        }
    }
    // 处理上部分路径的方法
    private void processHighPath(ArrayList<TokenNode> resHigh, TokenNode ICs, TokenNode Is,TokenNode Id,
                                 StopSet PHigh, TokenNode Ib1)
            throws NoSuchAlgorithmException, IOException {
        System.out.println("In High");
        TokenNode pull = null;
        StopSet PRightSemi = new StopSet();
        StopSet PLeftSemi = new StopSet();
        StopSet PLeft = new StopSet(), PRight = new StopSet();

        // 修改：使用实际起点 ICs（中部分最后一个点）来进行方向判断
        for (TokenNode node : PHigh.list) {
            if (SecureOrienting(Is, Id, node) == LEFT) {
                PLeft.list.add(node);
                System.out.println("这个节点在左边"+node);
            } else {
                PRight.list.add(node);
                System.out.println("这个节点在右边"+node);
            }
        }

        // 修改：使用实际起点 ICs 进行导航判断
        if (SecureOrienting(Is, Id, ICs) == LEFT) {
            if (PLeft.list.size() == 1) {
                pull = PLeft.list.get(0);
            } else if (PLeft.list.size() > 1) {
                StopSet[] sets = SecureSplitting(Is, Id, PLeft);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                pull = SecurePulling(Is, ICs, Ib1, Id, PLeftSemi, PRightSemi, LEFT);
            } else {
                StopSet[] sets = SecureSplitting(Is, Id, PRight);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                pull = SecurePulling(Is, ICs, Ib1, Id, PLeftSemi, PRightSemi, LEFT);
            }
        } else {
            if (PRight.list.size() == 1) {
                pull = PRight.list.get(0);
            } else if (PRight.list.size() > 1) {
                StopSet[] sets = SecureSplitting(ICs, Id, PRight);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                pull = SecurePulling(ICs, ICs, Ib1, Id, PLeftSemi, PRightSemi, RIGHT);
            } else {
                StopSet[] sets = SecureSplitting(ICs, Id, PLeft);
                PLeftSemi = sets[0];
                PRightSemi = sets[1];
                pull = SecurePulling(ICs, ICs, Ib1, Id, PLeftSemi, PRightSemi, RIGHT);
            }
        }

        if (PHigh.list.size() > 1) {
            resHigh.add(pull);
            PHigh.list.remove(pull);
            System.out.println("PHigh.list.size() = " + PHigh.list.size());
            ICs = pull;  // 更新当前点
            TokenNode[] next = new TokenNode[PHigh.list.size()];
            for (int i = 0; i < PHigh.list.size(); i++) {
                next[i] = PHigh.list.get(i);
            }
            //processHighPath(resHigh, ICs, Id, PHigh, Ib1);

            TokenNode[] more= new TokenNode[PHigh.list.size()];
            for(int i =0;i<PHigh.list.size();i++){
                more[i] = PHigh.list.get(i);
            }
            SecureNavigation(resHigh, ICs, Id, more);
        } else {
            resHigh.add(pull);
            PHigh.list.remove(pull);
            System.out.println("PHigh.list.size() = " + PHigh.list.size());
        }
    }

    // 处理中间部分路径的方法
    // 处理中间部分路径的方法
    private void processMidPath(ArrayList<TokenNode> resMid, TokenNode ICs, TokenNode Ib2,
                                StopSet PMid) throws NoSuchAlgorithmException, IOException {
        System.out.println("In Mid");
        long SVNHS = System.currentTimeMillis();
        TokenNode svnh = SecureVerticallyNearestHop(ICs, Ib2, PMid);
        long SVNHE = System.currentTimeMillis();
        System.out.println("(SVNHE-SVNHS) = " + (SVNHE - SVNHS));
        if (!svnh.equals(Ib2)) {
            if (PMid.list.size() > 1) {
                resMid.add(svnh);
                PMid.list.remove(svnh);
                System.out.println("PMid.list.size() = " + PMid.list.size());
                TokenNode[] next = new TokenNode[PMid.list.size()];
                for (int i = 0; i < PMid.list.size(); i++) {
                    next[i] = PMid.list.get(i);
                }
                System.out.println("list.size() = " + PMid.list.size());
                processMidPath(resMid, svnh, Ib2, PMid);
            } else {
                resMid.add(svnh);
                PMid.list.remove(svnh);
                System.out.println("PMid.list.size() = " + PMid.list.size());
            }
        }
    }
}
