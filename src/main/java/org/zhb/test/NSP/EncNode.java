package org.zhb.test.NSP;

import org.zhb.test.ckks.Ciphertext;
import org.zhb.test.pojo.TokenNode;
import it.unisa.dia.gas.jpbc.Element;
import lombok.Getter;

@Getter
public class EncNode {
    private final Ciphertext ex;
    private final Ciphertext ey;
    private final TokenNode id;

    public EncNode(Ciphertext ex, Ciphertext ey, TokenNode _id) {

//        this.esd = esd;
        this.id = _id;
        this.ex = ex;
        this.ey = ey;
    }
}
