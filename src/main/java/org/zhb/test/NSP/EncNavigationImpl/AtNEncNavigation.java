//package org.zhb.test.NSP.EncNavigationImpl;
//
//import org.zhb.test.pojo.TokenNode;
//import org.zhb.test.NSP.EncNavigation;
//import org.zhb.test.NSP.EncNavigationTools;
//import org.zhb.test.Omega.PK;
//
//import java.util.ArrayList;
//import java.util.List;
//
//public class AtNEncNavigation implements EncNavigation {
//    @Override
//    public void SecureNavigation(ArrayList<TokenNode> res, TokenNode Is, TokenNode Id, PK pk, TokenNode[] list) {
//        ArrayList<TokenNode>tokenNodeArrayList=new ArrayList<>(List.of(list));
//        TokenNode Ics=Is;
//        while (!tokenNodeArrayList.isEmpty()){
//            Ics= EncNavigationTools.getAlwaysToNearestPoint(Ics,Id,tokenNodeArrayList);
//            res.add(Ics);
//            tokenNodeArrayList.remove(Ics);
//        }
//
//    }
//}
