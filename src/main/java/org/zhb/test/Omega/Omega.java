package org.zhb.test.Omega;

import org.zhb.test.NSP.Times;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import it.unisa.dia.gas.jpbc.*;
import it.unisa.dia.gas.plaf.jpbc.pairing.PairingFactory;
import it.unisa.dia.gas.plaf.jpbc.pairing.a1.TypeA1CurveGenerator;
import lombok.SneakyThrows;
import org.apache.commons.codec.binary.Base64;
import org.zhb.test.utils.JsonUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.math.BigInteger;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;


public class Omega {

    // private  Pairing pairing;
    private BigInteger q1;//私钥
    private Field Zr;
    private ElementPowPreProcessing gPre;
    private ElementPowPreProcessing hPre;
    private ElementPowPreProcessing g1Pre;
    private ElementPowPreProcessing h1Pre;
//    private ElementPowPreProcessing gqPre;

    @SneakyThrows
    public static void main(String[] args) throws NoSuchAlgorithmException {
        Omega omega = new Omega();
        omega.Gen(256,new SK(),"C:\\Users\\zhb25\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources");

    }

    public PK Gen(int lambda, SK _sk, String fileName) {//|SK|=256,|PK|=520;
        SecureRandom rng = new SecureRandom();

        TypeA1CurveGenerator a1 = new TypeA1CurveGenerator(rng, 2, lambda);
        PairingParameters param = a1.generate();

        Pairing pairing = PairingFactory.getPairing(param);
        String ParamString = param.toString();

        Field<Element> G = pairing.getG1();
        Zr = pairing.getZr();
        q1 = param.getBigInteger("n0");
        BigInteger q2 = param.getBigInteger("n1");
        Element g = G.newRandomElement().getImmutable();

        gPre = g.getElementPowPreProcessing();
        PairingPreProcessing gPair = pairing.getPairingPreProcessingFromElement(g);
        Element u = G.newRandomElement().getImmutable();
        Element h = u.pow(q2).getImmutable();
        hPre = h.getElementPowPreProcessing();
        Element g1 = gPair.pairing(g).getImmutable();
        Element h1 = gPair.pairing(h).getImmutable();
        _sk.setQ1(q1);
        WriteSK(fileName + "/SK.json", q1);
//        gqPre = g_q.getElementPowPreProcessing();
        // System.out.println(G1.equals(pairing.getGT()));
        return new PK(g, h, pairing, h1, g1, ParamString);

    }

    public Element Enc(BigInteger m) {
        Element r = Zr.newRandomElement().getImmutable();
        return gPre.pow(m).getImmutable().mul(hPre.powZn(r)).getImmutable();
    }

    public Element Enc1(BigInteger m) {
        Element r = Zr.newRandomElement().getImmutable();
        return g1Pre.pow(m).getImmutable().mul(h1Pre.powZn(r)).getImmutable();
    }


    public Element ConcurrentEnc(BigInteger m) throws ExecutionException, InterruptedException {
        Element r = Zr.newRandomElement().getImmutable();
        FutureTask<Element> task00 = new FutureTask<>(() -> gPre.pow(m).getImmutable());
        FutureTask<Element> task01 = new FutureTask<>(() -> hPre.powZn(r).getImmutable());
        new Thread(task00, "t00").start();
        new Thread(task01, "t01").start();
        return task00.get().mul(task01.get()).getImmutable();
    }

    public Element ConcurrentEnc1(BigInteger m) throws ExecutionException, InterruptedException {
        Element r = Zr.newRandomElement().getImmutable();
        FutureTask<Element> task03 = new FutureTask<>(() -> g1Pre.pow(m).getImmutable());
        FutureTask<Element> task04 = new FutureTask<>(() -> h1Pre.powZn(r).getImmutable());
        new Thread(task03, "t03").start();
        new Thread(task04, "t04").start();
        return task03.get().mul(task04.get()).getImmutable();
    }

    /*    * 解离散对数问题
     * 使用pollard's lambda解离散对数
     * */
    public BigInteger Dec(Element C, PK pk, BigInteger _sk) {
        Element P = C.pow(_sk).getImmutable();

        //System.out.println(C.duplicate().pow(sk).equals(g.duplicate().pow(q1).pow(new BigInteger("123456"))));
        //true表示加密没问题
        ElementPowPreProcessing gqPre = pk.getG().pow(_sk)
                .getElementPowPreProcessing();
        BigInteger res = BigInteger.ZERO;

        while (!P.equals(gqPre.pow(res))) {
            res = res.add(BigInteger.ONE);
        }

        return res;
    }

    public BigInteger Dec1(Element C, PK pk, BigInteger _sk) {
        Element P = C.pow(_sk).getImmutable();

        //System.out.println(C.duplicate().pow(sk).equals(g.duplicate().pow(q1).pow(new BigInteger("123456"))));
        //true表示加密没问题
        ElementPowPreProcessing gqPre = pk.getG1().pow(_sk)
                .getElementPowPreProcessing();
        BigInteger res = BigInteger.ZERO;

        while (!P.equals(gqPre.pow(res))) {
            res = res.add(BigInteger.ONE);
        }

        return res;
    }

    @SneakyThrows
//    @Deprecated
    public BigInteger ConcurrentDec(Element C, PK pk, BigInteger _sk) {


        FutureTask<Element> task10 = new FutureTask<>(() -> C.pow(_sk));



        FutureTask<ElementPowPreProcessing> task11 = new FutureTask<>(() -> pk.getG().pow(_sk).getElementPowPreProcessing());

        new Thread(task10, "t10").start();
        new Thread(task11, "t11").start();
        Element P = task10.get();
        ElementPowPreProcessing gqPre = task11.get();
        BigInteger res = BigInteger.ZERO;

        while (!P.equals(gqPre.pow(res))) {
            res = res.add(BigInteger.ONE);
        }

        return res;

    }

    @Deprecated
    public BigInteger ConcurrentDec1(Element C, PK pk, BigInteger _sk) {
        Element P = C.pow(_sk).getImmutable();

        //true表示加密没问题
        ElementPowPreProcessing gqPre = pk.getG1().pow(_sk)
                .getElementPowPreProcessing();

        BigInteger res = BigInteger.ZERO;

        while (!P.equals(gqPre.pow(res))) {
            res = res.add(BigInteger.ONE);
        }

        return res;
    }

    //will@Deprecated，密钥应该要通过通信传输
    public BigInteger getQ1() {
        return q1;
    }

    @SneakyThrows
    public PK getPK(String fileName) {
        String jsonFile = JsonUtil.readJsonFile(fileName);
        ObjectMapper mapper = new ObjectMapper();
        JsonNode rootNode = mapper.readTree(jsonFile);
        byte[] g = Base64.decodeBase64(rootNode.get("g").asText());
        byte[] g1 = Base64.decodeBase64(rootNode.get("g1").asText());
        byte[] h = Base64.decodeBase64(rootNode.get("h").asText());
        byte[] h1 = Base64.decodeBase64(rootNode.get("h1").asText());
        String param = rootNode.get("param").asText();
        Pairing pairing = PairingFactory.getPairing("C:/Users/zhb25/Desktop/吴靖宇/hermes-system-core/Test/src/main/resources/map/ours.properties");
        Element ge = pairing.getG1().newElementFromBytes(g);
        Element g1e = pairing.getGT().newElementFromBytes(g1);
        Element he = pairing.getG1().newElementFromBytes(h);
        Element h1e = pairing.getGT().newElementFromBytes(h1);
        return new PK(ge, he, pairing, h1e, g1e, param);
    }

    public Element sub(Element C1, Element C2) {
        Element r = Zr.newRandomElement().getImmutable();
        return C1.div(C2).mul(hPre.powZn(r)).getImmutable();
    }

    public Element sub_G1(Element C1, Element C2) {
        Element r = Zr.newRandomElement().getImmutable();
        return C1.div(C2).mul(h1Pre.powZn(r)).getImmutable();
    }

    public Element add_G1(Element C1, Element C2) {
        return C1.mul(C2).mul(h1Pre.powZn(Zr.newRandomElement())).getImmutable();
    }

    public Element add_G1r(Element C1, Element C2) {
        long Mulrs = System.currentTimeMillis();
        Element immutable = C1.mul(C2).mul(h1Pre.powZn(Zr.newRandomElement())).getImmutable();
        long Mulre = System.currentTimeMillis();
        Times.timeMulR += (Mulre - Mulrs);
        Times.alltimes += (Mulre - Mulrs);
        return immutable;
    }

    public Element add(Element C1, Element C2) {
        return C1.mul(C2).mul(hPre.powZn(Zr.newRandomElement())).getImmutable();
    }

    public void SetByPk(PK pk) {
        gPre = pk.getG();
        hPre = pk.getH();
        g1Pre = pk.getG1();
        h1Pre = pk.getH1();
        Zr = pk.getE().getZr();
    }

    @SneakyThrows
    public void WriteSK(String fileName, BigInteger q1) {
        FileOutputStream outputStream = new FileOutputStream(new File("C:/Users吴靖宇/hermes-system-core/Test/src/main/resources/map/SK.json"));
        outputStream.write(Base64.encodeBase64(q1.toByteArray()));
        outputStream.close();
    }

}
