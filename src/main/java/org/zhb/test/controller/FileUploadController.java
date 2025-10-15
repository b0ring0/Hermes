package org.zhb.test.controller;

import edu.biu.scapi.exceptions.FactoriesException;
import org.apache.commons.io.FilenameUtils;
import org.dom4j.DocumentException;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.zhb.test.Algorithm.Floyd_Warshall;
import org.zhb.test.Omega.NewOmega;
import org.zhb.test.Omega.PK;
import org.zhb.test.Omega.SK;
import org.zhb.test.ckks.CKKSHelper;
import org.zhb.test.pojo.*;

import org.zhb.test.utils.JsonUtil;
import org.zhb.test.utils.OsmtoJson;
import org.zhb.test.utils.ThreadLocalUtil;

import javax.crypto.IllegalBlockSizeException;
import java.io.File;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidParameterSpecException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.zhb.test.utils.JsonUtil.WriteMapInJson;
import static org.zhb.test.utils.JsonUtil.writePPHsk;

//@RestController
//public class FileUploadController {
//
//    @PostMapping("/upload")
//    public Result<String> upload(MultipartFile file) throws Exception {
//        //把文件的内容上传存储到本地磁盘上
//        String originalFilename = file.getOriginalFilename();
//        //保证文件的名字是唯一的，从而防止文件覆盖
//        String filename = UUID.randomUUID().toString()+originalFilename.substring(originalFilename.lastIndexOf("."));
//        //file.transferTo(new File("C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\"+filename));
//        String url = AliOssUtil.uploadFile(filename,file.getInputStream());
//        System.out.println(url);
//        return Result.success(url);
//    }
//}
@RestController
@CrossOrigin
public class FileUploadController {
    @PostMapping("/upload")
    public Result<String> upload(MultipartFile file) throws IOException, DocumentException, FactoriesException, NoSuchAlgorithmException, InvalidParameterSpecException, InvalidKeyException, IllegalBlockSizeException, InterruptedException {
        long timebegin = System.currentTimeMillis();
        // 获取文件的原始文件名
        Map<String,Object> map = ThreadLocalUtil.get();
        Integer id = (Integer) map.get("id");
        String filename = file.getOriginalFilename();
        // 保证文件的名字是唯一的，从而防止文件覆盖


        // 定义本地存储路径，这里使用你之前代码中的路径，你可以根据实际情况修改
        String localPath = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\"+id+"\\map\\";

        // 创建本地存储的文件对象
        File localFile = new File(localPath + filename);
        // 如果本地存储目录不存在，则创建该目录
        if (!localFile.getParentFile().exists()) {
            localFile.getParentFile().mkdirs();
        }
        // 将上传的文件保存到本地
        file.transferTo(localFile);
        // 这里返回本地文件的访问路径，你可以根据实际情况调整
        String localUrl = localPath + filename;

        //----------------------------------------------------------------------
        //加密上传地图
        ConcurrentHashMap<Long, Integer> i2i = new ConcurrentHashMap<>();//id找索引
        ConcurrentHashMap<Long, Long> ii2i = new ConcurrentHashMap<>();//地图id找算法id
        ConcurrentHashMap<Long, Long> oi2i = new ConcurrentHashMap<>();//算法id找地图id
        System.out.println("这是localUrl："+localUrl);

        filename = FilenameUtils.getBaseName(filename);
        String outpath = "C:\\Users\\zhb\\Desktop\\springbootlearn\\files\\"+id+"\\"+filename+".json";

        OsmtoJson.getMap(localUrl, outpath);
        ConcurrentHashMap<Integer, node> apl = JsonUtil.getNodeList1(outpath, i2i, ii2i, oi2i);
        System.out.println("这是outpath前："+outpath);
        outpath = outpath.replaceAll("\\.[^.]+$", "");
        System.out.println("这是outpath后："+outpath);
        WriteMapInJson(outpath,i2i, ii2i, oi2i);

        Floyd_Warshall fw = new Floyd_Warshall(apl, i2i);
        fw.setup();
        fw.compute();



        PD_oracle pd_oracle = new PD_oracle(apl.size(), fw);
        CKKSHelper ckks = new CKKSHelper(2, 4, 10, 20);

        PRF_PRP_Hash pph = new PRF_PRP_Hash(256, ckks.getSecretKey());
        writePPHsk(outpath+"/pphsk.json", ckks.getSecretKey());
        System.out.println("pphsk已成功保存在："+outpath+"/pphsk.json");
        JsonUtil.saveContext(outpath,ckks.getContext());
        System.out.println("content已成功保存在："+outpath);
        JsonUtil.savePublicKeys(outpath,ckks.getPublicKeys());
        System.out.println("PublicKeys已成功保存在："+outpath);
        JsonUtil.saveSecretKey(outpath,ckks.getSecretKey());
        System.out.println("SecretKey已成功保存在："+outpath);
        PreEnc preEnc = new PreEnc(apl, fw, ckks);
        long dxtime1=System.currentTimeMillis();
        DX dx = new DX(pph, ii2i);
        for (node tmp : apl.values()) {
          dx.add(tmp);
        }
        long dxtime2=System.currentTimeMillis();
        long dxtime=dxtime2-dxtime1;
        System.out.println("dx已经构建完毕 用时：  "+dxtime);
        long arrtime1=System.currentTimeMillis();
        Arrlist arrlist = new Arrlist(fw, apl, pph, dx, preEnc, ii2i, pd_oracle);
        long arrtime2=System.currentTimeMillis();
        long arrtime=arrtime2-arrtime1;
        System.out.println("arrlist已经构建完毕 用时：  "+arrtime);
        arrlist.WriteArrList(outpath+"\\ArrList.json");
        System.out.println("arrlist："+outpath+"\\ArrList.json");

        dx.writeDX(outpath+"\\DX.json");
        System.out.println("dx已成功保存在："+outpath+"\\DX.json");
        //----------------------------------------------------------------------
        long timeend = System.currentTimeMillis();
        long timecost = timeend-timebegin;
        System.out.println("地图上传完毕 用时：  "+timecost);
        return Result.success(localUrl);
    }
}