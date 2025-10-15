package org.zhb.test.pojo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.SneakyThrows;

import javax.crypto.IllegalBlockSizeException;
import java.io.File;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;

public class QueryTokenGen {
    private final PRF_PRP_Hash pph;
    private final ArrayList<Long> querylist;
    private final ConcurrentHashMap<Long, Long> ii2i;
    private ArrayList<TokenNode> data;
    //data存放的是途经每个节点的token
    //token里是t2Tag = T2(SDP)  f4Tag = f4(SDP)  h1Tag = h1(SDP)

    public QueryTokenGen(PRF_PRP_Hash pph, ArrayList<Long> querylist, ConcurrentHashMap<Long, Long> ii2i) throws IllegalBlockSizeException {
        long tokenst = System.currentTimeMillis();
        this.ii2i = ii2i;

        this.pph = pph;
        this.querylist = querylist;
        data = new ArrayList<>();
        for (long t : querylist) {
            Long val = ii2i.get(t);
            byte[] Imsg = BigInteger.valueOf(val).toByteArray(), t2Tag = new byte[Imsg.length], f4Tag = new byte[32], h1Tag = new byte[32];
            System.out.println("ii2i.get(t) = " + val);
            pph.use_T2(Imsg, t2Tag);
            //t2Tag = T2(SDP)
            pph.use_F4(Imsg, f4Tag);
            //f4Tag = f4(SDP)
            h1Tag = pph.use_H1(Imsg);
            //h1Tag = h1(SDP)

            String sh1 = new BigInteger(h1Tag).toString(), st2 = new BigInteger(t2Tag).toString(), sf4 = new BigInteger(f4Tag).toString();
            TokenNode e = new TokenNode(st2, sf4, sh1, val);
            data.add(e);
        }
        long tokenet = System.currentTimeMillis();
        System.out.println("token产生(tokenet-tokenst) = " + (tokenet - tokenst) + "ms");
    }

    @SneakyThrows
    public static void writeJsonToken(String filiName, ArrayList<TokenNode> data) {
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode rootNode = mapper.createObjectNode();
        ArrayNode arrayNode = mapper.createArrayNode();
        data.forEach(e -> {
            ObjectNode objNode = mapper.createObjectNode();
            objNode.put("H1", e.H1str);
            objNode.put("F4", e.F4str);
            objNode.put("T2", e.T2str);
            objNode.put("id", String.valueOf(e.id));
            arrayNode.add(objNode);
        });
        rootNode.set("tokens", arrayNode);
        mapper.writeValue(new File(filiName), rootNode);
    }

    public ArrayList<TokenNode> getData() {
        return data;
    }

    public void setData(ArrayList<TokenNode> data) {
        this.data = data;
    }

}
