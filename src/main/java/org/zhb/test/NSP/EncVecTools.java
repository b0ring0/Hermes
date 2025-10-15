package org.zhb.test.NSP;


import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.ckks.Ciphertext;
import org.zhb.test.ckks.Context;
import org.zhb.test.ckks.PublicKeys;
import it.unisa.dia.gas.jpbc.Element;

import java.io.IOException;

public class EncVecTools {
    private static PublicKeys pk;
    //private static final NewOmega omega;
    private static Context context;
    private static CKKSHelper ckks = null;
    public EncVecTools(Context mcontext,PublicKeys publicKeys) throws IOException {
        context = mcontext;
        pk = publicKeys;
        ckks = new CKKSHelper(2, 4, 10, 20);
        ckks.SetContext(context);
        ckks.SetPublicKeys(pk);

    }
    public static EncVec getOV(EncNode s, EncNode d){

//        Element sy = s.getEy().getImmutable();
//        Element sx = s.getEx().getImmutable();
//        Element dx = d.getEx().getImmutable();
//        Element dy = d.getEy().getImmutable();
//        return new EncVec(omega.sub(dy,sy), omega.sub(sx,dx));
        Ciphertext sy = s.getEy();
        Ciphertext sx = s.getEx();
        Ciphertext dx = d.getEx();
        Ciphertext dy = d.getEy();
        return new EncVec(ckks.subtract(dy,sy),ckks.subtract(sx,dx));
    }
    public static EncVec getVO(EncNode s,EncNode d){

//        Element sy = s.getEy().getImmutable();
//        Element sx = s.getEx().getImmutable();
//        Element dx = d.getEx().getImmutable();
//        Element dy = d.getEy().getImmutable();
//        return new EncVec(omega.sub(sy,dy), omega.sub(dx,sx));
        Ciphertext sy = s.getEy();
        Ciphertext sx = s.getEx();
        Ciphertext dx = d.getEx();
        Ciphertext dy = d.getEy();
        return new EncVec(ckks.subtract(sy,dy),ckks.subtract(dx,sx));
    }
    public static Ciphertext ENCS_SD_SP(EncVec esd, EncVec esp){
//        Element first = pk.getE().pairing(esd.getEvec()[0], esp.getEvec()[0]).getImmutable();
//        Element second = pk.getE().pairing(esd.getEvec()[1], esp.getEvec()[1]).getImmutable();
//
//        return omega.add_G1(first,second).getImmutable();
        Ciphertext first = ckks.multiply(esd.getEvec()[0], esp.getEvec()[0] );
        //Double first_re = ckks.decrypt(first);

        Ciphertext second = ckks.multiply(esd.getEvec()[1], esp.getEvec()[1] );
        //Double second_re = ckks.decrypt(second);
        //Ciphertext first_new = ckks.encrypt(first_re);
        //Ciphertext second_new = ckks.encrypt(second_re);
        return ckks.add(first,second);

    }


}
