package org.zhb.test.NSP;


import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.ckks.Ciphertext;
import org.zhb.test.ckks.PublicKeys;
import it.unisa.dia.gas.jpbc.Element;

import java.io.IOException;

public class EncVec {
    private final Ciphertext[] Evec = new Ciphertext[2];
    private static PublicKeys pk;
    //private static NewOmega omega;
    private static CKKSHelper ckks;
    //node序号
//    private PK pk;

    static {
//         omega = new NewOmega();
//        pk = omega.getPK("C:\\Users\\zhb\\Desktop\\信安作品赛\\newHermes\\src\\main\\resources\\PK.json");
//        omega.SetByPk(pk);
        ckks = new CKKSHelper(2, 4, 10, 20);

    }

    EncVec(EncNode s, EncNode d) {//ENC向量SD=


/*        System.out.println("d的ex："+d.getEx().getClass().toString());
        System.out.println("d的ey："+d.getEy().getClass().toString());
        System.out.println("s的ex："+d.getEx().getClass().toString());
        System.out.println("s的ey："+s.getEy().getClass().toString());*/

        Evec[0] = ckks.subtract(d.getEx(),s.getEx());
        Evec[1] = ckks.subtract(d.getEy(),s.getEy());
        //Evec[0] = omega.sub(d.getEx(), s.getEx());// s.getEx().div(d.getEx().duplicate()).mul(pk.getH().powZn(pk.getE().getZr().newRandomElement()));
        //Evec[1] = omega.sub(d.getEy(), s.getEy());// s.getEy().div(d.getEy().duplicate()).mul(pk.getH().powZn(pk.getE().getZr().newRandomElement()));

        //System.out.println("sub执行完毕！！！！");


    }

    public EncVec(Ciphertext s, Ciphertext d) {

        Evec[0] = s;
        Evec[1] = d;


    }

    public Ciphertext[] getEvec() {
        return Evec;
    }
}
